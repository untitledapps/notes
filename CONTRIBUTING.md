# Contributing

Issues and pull requests are welcome. The app speaks several languages (see [Translations](#translations)),
but English is its primary language: write issues, pull requests, code comments and new app texts
in English first, short and plain. The other languages follow from the English text.

## Building

You need JDK 21 or later and the Android SDK (Android Studio installs both). The code the Untitled
apps share is in [Untitled Kit](https://github.com/untitledapps/kit), a submodule in `kit/`, so clone
with it:

```sh
git clone --recurse-submodules https://github.com/untitledapps/notes
cd notes
./gradlew assembleRelease
```

Already cloned without it? Run `git submodule update --init`. A change to the kit goes in its own
repository.

The APK is written to `app/build/outputs/apk/release/`. Release builds run the unit tests first;
a failing test stops the build.

The unit tests include screen tests that compare each screen with a reference image in
`app/src/test/screenshots`. Those images are drawn on Windows; on Linux or macOS fonts differ
slightly, so add `-Proborazzi.test.verify=false` to any command that runs the unit tests (the
screens are still opened, only the pixel comparison is skipped). After a change to a screen,
record its new images with `./gradlew testDebugUnitTest -Proborazzi.test.verify=false -Proborazzi.test.record=true`.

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

## Other Untitled apps

Other Untitled apps signed with the same key can search the notes, tasks and groceries, open
them, add a note, a task or a grocery item, check them off, read counts and places, and follow
the app's colors. Everything they need
is in [`NotesContract.kt`](https://github.com/untitledapps/kit/blob/main/contract/src/main/java/io/github/untitledapps/contract/NotesContract.kt),
in [Untitled Kit](https://github.com/untitledapps/kit) (the `kit/` submodule), which every Untitled
app uses, so both sides always share the same file.

- **Access**: the signature permission `io.github.untitledapps.permission.ACCESS_DATA`
  (`…ACCESS_DATA_DEBUG` for debug builds, which are signed with the debug key). Both apps declare
  it with `protectionLevel="signature"`, so the install order doesn't matter; the other app also
  asks for it (`<uses-permission>`) and lists the package in `<queries>`.
- **Data**: a content provider at `content://io.github.untitledapps.notes.data`
  (`….notes.debug.data` for debug builds).

| URI | What |
| --- | --- |
| `search?q=…&limit=20&types=note,task,grocery` | Query: items matching, case and accents ignored, best first. |
| `recent?limit=5&types=…` | Query: latest notes, tasks to do, groceries to buy (limit per type). |
| `notes` | Insert `text` (and optional `title`): a new note. Returns `notes/<id>`. |
| `tasks` | Insert `text`: a new task, read like the quick field (a date in it sets a reminder). Returns `tasks/<id>`. |
| `tasks/<id>` | Update `done` = 1 or 0 (no value toggles). |
| `groceries` | Insert `text` (optional `store_id`, `quantity`): a grocery item. Returns `groceries/<id>`. |
| `groceries/<id>` | Update `done` = 1 or 0: in the cart or not. |
| `notes/<id>`, `tasks/<id>`, `groceries/<id>` | Delete (since version 2): takes back an item this app inserted less than a minute ago (an Undo). Notes and tasks go to the trash. Anything else returns 0. |
| `stores` | Query: the stores, with their color, items left and place. |
| `summary` | Query: one row, late tasks, today's, tasks left, groceries left, notes, and since version 2 whether the app's sounds are on. |
| `info` | Query: one row, contract version, app version, sections turned on. |
| `theme` | Query: one row, theme mode, color source, seed color, palette style, contrast, pure black. |

Rows have `_id`, `item_id`, `type`, `title`, `snippet`, `updated_at`, `done`, `list_name`,
`locked`, then `color`, `favorite`, `reminder_at`, `repeats`, `steps_done`, `steps_total` and the
place (`place_name`, `place_trigger`, `place_lat`, `place_lon`, `place_radius`,
`place_every_visit`, `place_here`). Locked notes give their title only. Sections turned off in
the app are left out. A ContentObserver on the root URI (with descendants) hears every change,
once it is saved, and each way in or out of a place. `NotesContract.openIntent(type, id)` opens
a note in the editor, a task's card, or a grocery's store; `newIntent(type)` opens the app's own
"new" screen. Untitled Notes rings place reminders itself: other apps only show them.

**Versions.** The apps update on their own, so either may be older. `NotesContract.VERSION` goes
up with each addition; read the installed one with `installedVersion()` (0: not reachable). Only
additions, never a rename, a removal or a new meaning; clients read columns by name and skip
values they don't know.

## Pull requests

Before opening one, run:

```sh
./gradlew lintRelease testDebugUnitTest
```

and add a line to [CHANGELOG.md](CHANGELOG.md) under the next version.

The interface tests (`app/src/androidTest`) run on a phone or an emulator, and on every pull
request that touches the app. To run them yourself, with one device connected:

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
2. Do the same in [Untitled Kit](https://github.com/untitledapps/kit): it holds the texts the
   Untitled apps share (colors, What's new, updates…). A test fails while one is missing.
3. Add the code to `localeFilters` in [`app/build.gradle.kts`](app/build.gradle.kts).

Keep `%1$s`, `%d` and the Markdown symbols of `welcome_body` as they are. The changelog
(What's new) stays in English.
