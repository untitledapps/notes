<div align="center">

<img src="docs/icon.png" alt="" width="112" />

# Untitled Notes

**Notes, tasks, groceries. That's it.**

<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/untitledapps/notes/badges/version-dark.svg" /><img src="https://raw.githubusercontent.com/untitledapps/notes/badges/version-light.svg" alt="Latest version" /></picture></a>
<a href="https://github.com/untitledapps/notes/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/untitledapps/notes/badges/downloads-dark.svg" /><img src="https://raw.githubusercontent.com/untitledapps/notes/badges/downloads-light.svg" alt="Downloads" /></picture></a>
<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/android-dark.svg" /><img src="docs/badges/android-light.svg" alt="Android 12+" /></picture></a>
<a href="LICENSE"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/license-dark.svg" /><img src="docs/badges/license-light.svg" alt="License: GPL-3.0" /></picture></a>

<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/download-dark.svg" /><img src="docs/badges/download-light.svg" alt="Download the APK" height="52" /></picture></a>&nbsp;
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/untitledapps/notes"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/obtainium-dark.svg" /><img src="docs/badges/obtainium-light.svg" alt="Get it on Obtainium" height="52" /></picture></a>

<sub>Android 12 or later · Updates install over the previous version and keep your data</sub>

[Features](#features) · [On purpose](#on-purpose) · [Privacy](#privacy) · [FAQ](#faq)

<br />

<img src="docs/demo.gif" alt="Checking off groceries and tasks in Untitled Notes" width="300" />

</div>

&nbsp;

An Android app for the small lists of everyday life. Everything stays on your phone.

## Features

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/1_notes.png" alt="Notes" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/2_tasks.png" alt="Tasks" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/3_groceries.png" alt="Groceries" /></td>
  </tr>
  <tr>
    <td valign="top"><b>Notes</b><br />Markdown styled as you type, checklists you can tick, labels and favorites.</td>
    <td valign="top"><b>Tasks</b><br />Reminders you can check off or snooze right from the notification.</td>
    <td valign="top"><b>Groceries</b><br />One list per store, sorted by aisle, with quantities.</td>
  </tr>
</table>

- **One widget** for your tasks, a grocery list or a note, at any size.
- **Your data stays yours**: a trash, a daily backup to a folder you pick, and export or import as
  one file.
- **Material 3 Expressive**, in your wallpaper's colors or one you choose.
- **Only what you use**: Notes, Tasks and Groceries can each be turned off.

## On purpose

Untitled Notes leaves things out, on purpose:

- **No sync** and **no account**: nothing to sign up for, nothing to sign in to.
- **No ads**, **no trackers**, **no subscription**.
- **No AI features**: your notes are only read by you.
- **No Internet**: the app doesn't even have the permission.

## Privacy

- **No Internet permission**: the app cannot send anything anywhere.
- **No cloud backup**: Android's cloud backup and phone-to-phone transfer are turned off.
- **Notifications, alarms and run at startup** are only used for your reminders, and for the task
  list if you pin it to the notifications.
- **Battery optimization** is only turned off if you allow it, so reminders still ring on phones
  that stop apps in the background.

<details>
<summary>The full list of permissions</summary>

<br />

| Permission | Why |
| --- | --- |
| Notifications | Show reminders, and the task list if you pin it there. |
| Alarms & reminders | Ring reminders at the exact minute, not a few minutes late. |
| Run at startup | Set reminders again after the phone restarts. |
| Ignore battery optimizations | Only if you allow it: keeps reminders on time on phones that stop apps in the background. |
| Wake lock, foreground service, network state | Added by Android's WorkManager library, which runs the daily backup. Network state only tells whether a connection exists; without the Internet permission the app still cannot use it. |

</details>

## FAQ

<details>
<summary><b>How do I move to a new phone?</b></summary>

<br />

In Settings, use **Export** to save everything as one file, copy it to the new phone, then use
**Import** there. Android's own transfer doesn't carry the app's data: it's turned off, on purpose.

</details>

<details>
<summary><b>Where is my backup?</b></summary>

<br />

In the folder you picked in Settings. The app writes a backup there once a day. You can also
export everything by hand at any time.

</details>

<details>
<summary><b>My reminders ring late. What can I do?</b></summary>

<br />

Allow **Alarms & reminders** for the app, and set its battery use to **Unrestricted**. Some phones
stop apps in the background to save battery, which delays reminders.

</details>

<details>
<summary><b>Why is there no sync?</b></summary>

<br />

Sync needs the Internet and usually an account. The app has neither, so your lists never leave
your phone. To copy them elsewhere, use Export and Import.

</details>

<details>
<summary><b>How do I know an APK really comes from here?</b></summary>

<br />

Every release is signed with the same key. Compare the APK's signing certificate with this
SHA-256 fingerprint, for example with [AppVerifier](https://github.com/soupslurpr/AppVerifier):

```
io.github.untitledapps.notes
9C:5B:2E:B7:1A:3B:76:18:19:DB:16:51:74:D2:32:A8:36:1A:7B:C9:72:50:7D:58:A9:59:38:56:E1:15:F2:76
```

</details>

## License

Untitled Notes is free software, released under the [GNU General Public License v3.0](LICENSE).
To build it or contribute, see [CONTRIBUTING.md](CONTRIBUTING.md).

&nbsp;

<div align="center">
  <a href="https://github.com/untitledapps"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/mark-dark.png" /><img src="docs/mark-light.png" alt="untitled" width="36" /></picture></a>
  <br />
  <sub><b>Untitled, on purpose.</b></sub>
  <br />
  <sub>Made with 💜 by <a href="https://github.com/Lythedd">Lythed</a>* · <a href="CHANGELOG.md">What's new</a></sub>
  <br />
  <sub><sub>* Human ideas, AI code.</sub></sub>
</div>
