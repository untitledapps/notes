<div align="center">

<img src="docs/icon.png" alt="" width="112" />

# Untitled Notes

**Notes, tasks, groceries. That's it.**

<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/untitledapps/notes/badges/version-dark.svg" /><img src="https://raw.githubusercontent.com/untitledapps/notes/badges/version-light.svg" alt="Latest version" /></picture></a>
<a href="https://github.com/untitledapps/notes/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/untitledapps/notes/badges/downloads-dark.svg" /><img src="https://raw.githubusercontent.com/untitledapps/notes/badges/downloads-light.svg" alt="Downloads" /></picture></a>
<a href="#install"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/android-dark.svg" /><img src="docs/badges/android-light.svg" alt="Android 12+" /></picture></a>
<a href="LICENSE"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/license-dark.svg" /><img src="docs/badges/license-light.svg" alt="License: GPL-3.0" /></picture></a>

<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/download-dark.svg" /><img src="docs/badges/download-light.svg" alt="Download the APK" height="52" /></picture></a>&nbsp;
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/untitledapps/notes"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/obtainium-dark.svg" /><img src="docs/badges/obtainium-light.svg" alt="Get it on Obtainium" height="52" /></picture></a>

<br /><br />

<img src="docs/demo.gif" alt="Checking off groceries and tasks in Untitled Notes" width="300" />

</div>

&nbsp;

An Android app for the small lists of everyday life. It works offline, has no account and no
ads, and does not even ask for Internet access: everything stays on your phone.

## Three lists, one app

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/1_notes.png" alt="Notes" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/2_tasks.png" alt="Tasks" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/3_groceries.png" alt="Groceries" /></td>
  </tr>
  <tr>
    <td valign="top">
      <h3>Notes</h3>
      Markdown styled as you type: headings, bold, checklists you can tick, quotes. Labels with a
      color or an emoji, favorites, search, list or grid.
    </td>
    <td valign="top">
      <h3>Tasks</h3>
      Reminders for this evening, tomorrow, next week or any time. Check them off or snooze them
      from the notification, or pin the whole list there.
    </td>
    <td valign="top">
      <h3>Groceries</h3>
      One list per store. Aisles sort a list in shop order, − and + change quantities, and one
      search covers every store.
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/4_note.png" alt="A note being edited" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/5_dark.png" alt="Dark theme" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/6_settings.png" alt="Settings" /></td>
  </tr>
</table>

**Also in the box**

- **One widget** that shows your tasks, your grocery lists or a note, at any size.
- **Your data stays yours**: a trash for deleted notes and tasks, a daily backup to a folder you
  pick, and export or import of everything as one JSON file.
- **Material 3 Expressive** design, with colors from your wallpaper or a color you choose.
- Each part (Notes, Tasks, Groceries) can be turned off in Settings.

## Privacy

The app has **no Internet permission**: it cannot send anything anywhere. Android's cloud backup
and phone-to-phone transfer are turned off too, so to move to a new phone, use Export and Import
in Settings. These are the only permissions it asks for:

| Permission | Why |
| --- | --- |
| Notifications | Show reminders, and the task list if you pin it there. |
| Alarms & reminders | Ring reminders at the exact minute, not a few minutes late. |
| Run at startup | Set reminders again after the phone restarts. |
| Ignore battery optimizations | Only if you allow it: keeps reminders on time on phones that stop apps in the background. |
| Wake lock, foreground service, network state | Added by Android's WorkManager library, which runs the daily backup. Network state only tells whether a connection exists; without the Internet permission the app still cannot use it. |

## Install

Android 12 or later.

- **[Download the APK](https://github.com/untitledapps/notes/releases/latest)** from the latest
  release and open it.
- Or add the repository to **[Obtainium](https://github.com/ImranR98/Obtainium)**, which
  installs updates for you.

Every release is signed with the same key. Updates install over the previous version and keep
your data.

To check that an APK really comes from this repository, compare its signing certificate with this
SHA-256 fingerprint, for example with [AppVerifier](https://github.com/soupslurpr/AppVerifier):

```
io.github.untitledapps.notes
9C:5B:2E:B7:1A:3B:76:18:19:DB:16:51:74:D2:32:A8:36:1A:7B:C9:72:50:7D:58:A9:59:38:56:E1:15:F2:76
```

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

&nbsp;

<div align="center">
  <a href="https://github.com/untitledapps"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/mark-dark.png" /><img src="docs/mark-light.png" alt="untitled" width="36" /></picture></a>
  <br />
  <sub>Made with 💜 by <a href="https://github.com/Lythedd">Lythed</a>* · <a href="CHANGELOG.md">What's new</a></sub>
  <br />
  <sub><sub>* Human ideas, AI code.</sub></sub>
</div>
