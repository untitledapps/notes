# Security

Untitled Notes has no server and no account: notes, tasks, groceries and places stay on the
phone. The app goes online only when you ask it to:

- **"Check for updates"** (off unless you turn it on): once a day, when you open the app, it asks
  GitHub for the latest version.
- **Picking a place**: the map comes from OpenFreeMap and the search from Photon, only while the
  place picker is open. They get the area shown and what you type, never your notes or your
  position in the background.

Your location is read on the phone, only to ring reminders by place, and is never sent anywhere.

Other Untitled apps can read and add to your data through a content provider (see
[CONTRIBUTING.md](CONTRIBUTING.md#other-untitled-apps)). It is guarded by a signature permission:
only apps signed with the same key get in.

Locking a note hides it, it does not encrypt it: backups and exports keep its text readable. The app
asks for your fingerprint or screen lock before an export, or when you pick the backup folder.

If you find a problem (data that leaks out, a way around that permission, an exported component
other apps can abuse, a backup that exposes more than it should), please report it privately
through
[GitHub's private vulnerability reporting](https://github.com/untitledapps/notes/security/advisories/new)
rather than in a public issue.

Only the latest release gets fixes.
