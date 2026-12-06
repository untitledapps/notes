# Contributing

Issues and pull requests are welcome. The app's text is in English; keep it short and plain.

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
