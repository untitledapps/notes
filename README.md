# Untitled Notes

Notes, tasks, groceries. That's it.

An Android app for the small lists of everyday life. It works offline, has no account and no
ads, and does not even ask for Internet access: everything stays on your phone.

## What it does

- **Notes** in Markdown, styled as you type: headings, bold, checklists you can tick, quotes.
  Labels with a color or an emoji, favorites, search, list or grid.
- **Tasks** with reminders (this evening, tomorrow, next week or any time), a short note and
  labels. Check them off or snooze them from the notification, or pin the whole list there.
- **Groceries** with one list per store. Aisles sort a list in shop order, the − and + buttons
  change quantities, and one search covers every store. Checking an item can check it in your
  other stores too.
- **One widget** that shows your tasks, your grocery lists or a note, at any size.
- **Your data** stays yours: a trash for deleted notes and tasks, a daily backup to a folder you
  pick, and export or import of everything as one JSON file.
- **Material 3 Expressive** design, with colors from your wallpaper or a color you choose.

Each part (Notes, Tasks, Groceries) can be turned off in Settings.

## Requirements

Android 12 or later.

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

## Contributing

Issues and pull requests are welcome. Before opening a pull request, run:

```sh
./gradlew lintRelease testDebugUnitTest
```

and add a line to [CHANGELOG.md](CHANGELOG.md) under the next version. The app's text is in
English; keep it short and plain.

## License

Untitled Notes is free software, released under the [GNU General Public License v3.0](LICENSE).
