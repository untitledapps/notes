# Contributing

Issues and pull requests are welcome. The app speaks several languages (see [Translations](#translations)),
but English is its primary language: write issues, pull requests, code comments and new app texts
in English first, short and plain. The other languages follow from the English text.

## Building

You need JDK 21 or later and the Android SDK (Android Studio installs both).

```sh
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. Release builds run the unit tests first;
a failing test stops the build.

Without a signing key, release builds are signed with the debug key, which is fine for trying the
app. To sign with your own key, create one:

```sh
keytool -genkeypair -v -keystore untitled-release.jks -alias untitled -keyalg RSA -keysize 4096 -validity 10000
```

Keep it outside the repository, then add these lines to `~/.gradle/gradle.properties` (or set
environment variables with the same names):

```properties
UNTITLED_STORE_FILE=/path/to/untitled-release.jks
UNTITLED_STORE_PASSWORD=…
UNTITLED_KEY_ALIAS=untitled
UNTITLED_KEY_PASSWORD=…
```

## Pull requests

Before opening one, run:

```sh
./gradlew lintRelease testDebugUnitTest
```

and add a line to [CHANGELOG.md](CHANGELOG.md) under the next version.

The interface tests (`app/src/androidTest`) run on a phone or an emulator, and on every pull
request. To run them yourself, with one device connected:

```sh
./gradlew connectedDebugAndroidTest
```

They install a separate debug app (`io.github.untitledapps.notes.debug`), so the data of the app
you use every day is left alone. With several devices connected, pick one with `ANDROID_SERIAL`.

## Startup profile

The `baselineprofile` module lists the code Android compiles ahead, at install, so the app opens
and scrolls smoothly from the first launch. The result is committed in
`app/src/release/generated/baselineProfiles/`. After big changes, regenerate it with an emulator or
a phone (Android 13 or later) connected:

```sh
./gradlew :app:generateReleaseBaselineProfile
```

## Translations

The app speaks English and French. Every text is in
[`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml); each language has
its own copy in `values-xx` (French: [`values-fr`](app/src/main/res/values-fr/strings.xml)).

To fix a translation, edit that language's file. To add a language:

1. Copy `values/strings.xml` to `values-xx/strings.xml` (`xx`: the language code, `pt-rBR` for
   Brazilian Portuguese) and translate the texts, not the `name`s.
2. Add the code to `localeFilters` in [`app/build.gradle.kts`](app/build.gradle.kts).

Keep `%1$s`, `%d` and the Markdown symbols of `welcome_body` as they are. The changelog
(What's new) stays in English.
