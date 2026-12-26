<div align="center">

<img src="docs/icon.png" alt="" width="112" />

# Untitled Notes

**Notes, tasks, groceries.**

<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/untitledapps/notes/badges/version-dark.svg" /><img src="https://raw.githubusercontent.com/untitledapps/notes/badges/version-light.svg" alt="Latest version" /></picture></a>
<a href="https://github.com/untitledapps/notes/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/untitledapps/notes/badges/downloads-dark.svg" /><img src="https://raw.githubusercontent.com/untitledapps/notes/badges/downloads-light.svg" alt="Downloads" /></picture></a>
<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/android-dark.svg" /><img src="docs/badges/android-light.svg" alt="Android 8+" /></picture></a>
<a href="LICENSE"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/license-dark.svg" /><img src="docs/badges/license-light.svg" alt="License: GPL-3.0" /></picture></a>

<a href="https://github.com/untitledapps/notes/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/download-dark.svg" /><img src="docs/badges/download-light.svg" alt="Download the APK" height="52" /></picture></a>&nbsp;
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/untitledapps/notes"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/badges/obtainium-dark.svg" /><img src="docs/badges/obtainium-light.svg" alt="Get it on Obtainium" height="52" /></picture></a>

[Features](#-features) · [On purpose](#%EF%B8%8F-on-purpose) · [Privacy](#-privacy) · [FAQ](#-faq)

An Android app for the small lists of everyday life. Everything stays on your phone.

## ✨ Features

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/1_notes.png" alt="Notes" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/2_tasks.png" alt="Tasks" /></td>
    <td align="center" width="33%"><img src="docs/screenshots/3_groceries.png" alt="Groceries" /></td>
  </tr>
  <tr>
    <td valign="top"><b>📝 Notes</b><br />Markdown styled as you type, checklists you can tick, labels and favorites.</td>
    <td valign="top"><b>✅ Tasks</b><br />Reminders, repeats and steps. Check them off or snooze them right from the notification, or pin the whole list there.</td>
    <td valign="top"><b>🛒 Groceries</b><br />One list per store, sorted by aisle, with quantities.</td>
  </tr>
</table>
</div>

- **Reminders by place**: when you arrive somewhere or leave, for a task, a note or a store, once or at every visit. Pick the place on a map in your colors, or keep it in your places (home, work…).
- **Earlier versions of your notes**: see what a note said before, and restore it.
- **Widgets that match your home screen**: tasks, a grocery list or a note, each with its own theme, tint, opacity and text size.
- **Your data stays yours**: a trash, a daily backup to a folder you pick, and export or import as
  one file.
- **Material 3 Expressive**, in your wallpaper's colors or one you choose.
- **Only what you use**: Notes, Tasks and Groceries can each be turned off.
- And much more.

<h2 align="center">☁️ On purpose</h2>

Untitled Notes leaves things out, on purpose:

- **No sync** and **no account**: nothing to sign up for, nothing to sign in to.
- **No ads**, **no trackers**, **no subscription**.
- **No AI features**: your notes are only read by you.

<h2 align="center">🔒 Privacy</h2>

- **Internet only when you need it**: for updates, if you say yes (once a day, when you open the app, it asks GitHub if there’s a new update), and for the map and place search while you pick a place for a reminder. Nothing more.
- **Your location stays on the phone**: Android itself watches the places of your reminders. The app never sends where you are, only what you type in the place search.
- **No cloud backup**: Android's cloud backup and phone-to-phone transfer are turned off.
- **Notifications, alarms and run at startup** are only used for your reminders, and for the task
  list if you pin it to the notifications.
- **Other apps can't read your lists**: only other Untitled apps, signed with the same key, can
  search them, open them and add notes or tasks.
- **Battery optimization** stays on unless you turn it off for the app, so reminders still ring on
  phones that stop apps in the background.

<details>
<summary>The full list of permissions</summary>

<br />

| ⚙️ Permission | ❔ Why |
| --- | --- |
| Notifications | Show reminders, persistent Tasks list if pinned. |
| Alarms & Reminders | Ring reminders at the exact time. |
| Run at startup | Set reminders again after the phone restarts. |
| Ignore battery optimizations | Only if you allow it. Keeps reminders on time on phones that stop apps in the background. |
| Fingerprint or screen lock | Unlock the notes you locked. |
| Location, also in the background | Only if you set a reminder by place: Android tells the app when you arrive or leave, even when it's closed. |
| Internet | Updates, only if you turn on Settings › Updates › “Check for updates”: once a day, when you open the app, it asks GitHub if there’s a new update. The map ([OpenFreeMap](https://openfreemap.org)) and place search ([Photon](https://photon.komoot.io)), only while you pick a place. |
| Untitled apps: your notes and tasks | Declared by the app, not asked: only other Untitled apps signed with the same key get it. |
| Wake lock, Foreground Service | Added by Android's WorkManager library, which runs the daily backup. |
| Network state, Wi-Fi state | Added by WorkManager and by the map's library, [MapLibre](https://maplibre.org). They only tell whether there is a connection, and which kind. |

</details>

<h2 align="center">📜 FAQ</h2>

<details>
<summary><b>How do I move to a new phone?</b></summary>

<br />

In Settings › Data, use **Export everything** to save it all as one file, copy it to the new phone,
then use **Import a backup** there. Android's own transfer doesn't carry the app's data: it's turned off, on purpose.

</details>

<details>
<summary><b>Where is my backup?</b></summary>

<br />

In the folder you picked in Settings › Data. The app writes a backup there once a day and keeps the
last 7. You can also export everything by hand at any time.

</details>

<details>
<summary><b>My Reminders ring late. What can I do?</b></summary>

<br />

Allow **Alarms & Reminders** for the app, and set its battery use to **Unrestricted**. Some phones
stop apps in the background to save battery, which delays Reminders. If they're still a few
minutes late, turn on **Exact reminders** in Settings › Tasks.

</details>

<details>
<summary><b>Are locked notes encrypted?</b></summary>

<br />

No. A lock hides the note behind your fingerprint or screen lock: in the list, the search and the
widgets. Backups and exports keep it readable: the app asks for your fingerprint or screen lock before
an export, or when you pick the backup folder. Keep those files somewhere safe.

</details>

<details>
<summary><b>I deleted something by mistake.</b></summary>

<br />

Tap **Undo** right away, or find it in the **Trash**, in Settings › Data. Deleted notes and tasks stay
there for 30 days, or as long as you chose.

</details>

<details>
<summary><b>How do I add something from another app?</b></summary>

<br />

Share it, then pick **Untitled Notes**: a link or some text becomes a note, a task or grocery
items.

</details>

<details>
<summary><b>Can I type the date in a quick task?</b></summary>

<br />

Yes, in English or French: "Call Paul tomorrow 6pm", "Dentist in 3 days at 10am", "Gym on friday
morning". Repeats work too: "Gym every monday 6pm". The date shows up before you add the task; tap it
to leave it out.

</details>

<details>
<summary><b>Can I keep some tasks out of the notification?</b></summary>

<br />

Yes: hold the bell, then pick which labels show up. Handy for daily routines.

</details>

<details>
<summary><b>Why is there no sync?</b></summary>

<br />

Sync needs a server and usually an account. The app has neither, so your lists never leave
your phone. To copy them elsewhere, use **Export** and **Import**.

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

<h2 align="center">📖 License</h2>

Untitled Notes is free software, released under the [GNU General Public License v3.0](LICENSE).
To build it or contribute, see [CONTRIBUTING.md](CONTRIBUTING.md).

<div align="center">
  <a href="https://github.com/untitledapps"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/mark-dark.png" /><img src="docs/mark-light.png" alt="untitled" width="36" /></picture></a>
  <br />
  <sub>Made with 💜 by <a href="https://github.com/Lythedd">Lythed</a>*</sub>
  <br />
  <sub><sub>* Human ideas, AI code. 🤖</sub></sub>
</div>
