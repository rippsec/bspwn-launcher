# bspwn launcher

A minimal, text-only Android home screen in the colours of the [bspwn](https://github.com/rippsec/bspwn) desktop.
Plain Java, no libraries, no background service. Android 5.0 or newer.

- **Home:** clock, date and up to six pinned apps.
- **Swipe left:** every app, alphabetical. Type to filter; the keyboard's Go key opens the first match.
- **Long-press:** pin or unpin an app.

## Build

Needs JDK 17+, `zip`, and an Android SDK with `platforms;android-35` and `build-tools;35.0.0`
(set `ANDROID_HOME` to its location; `JAVA_HOME` is used when set).

```sh
./build.sh            # build/launcher.apk
./build.sh install    # build and install over adb
```

The first build creates `signing.keystore`. Keep it: updates must be signed with the same key.

## Font

Atkinson Hyperlegible Mono, SIL Open Font License (`assets/OFL.txt`).

## License

GPL-2.0-only (`LICENSE`), copyright rippsec and contributors. The font keeps its own licence.
