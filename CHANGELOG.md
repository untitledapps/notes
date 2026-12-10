# Changelog

Versions follow [Semantic Versioning](https://semver.org): MAJOR.MINOR.PATCH.
MAJOR changes break compatibility (e.g. the backup format), MINOR adds features, PATCH fixes bugs.
The version is set in `app/build.gradle.kts` (`appVersion`).

## 1.3.0
- Everywhere
  - Runs on Android 8 and up, not just Android 12. Below 12, colors come from the app's own palette.
  - Fits small screens and large text better.
- Updates
  - New Updates section in Settings. Obtainium is recommended: it installs each new version for you.
  - "Notify me": at each launch, the app asks GitHub if there's a new update. Nothing more. Off unless you turn it on.
  - No Obtainium and no "Notify me"? After a month, a reminder that an update may be out.
- Tasks
  - The widget and the notification show a task's steps: "2/5".
- Settings
  - Clearer card when reminders could run late, with a button for each setting to fix.
  - The tour can't be replayed anymore: it's offered once, on first launch.

## 1.2.0
- Getting started
  - A short guided tour on first launch: try the swipe, see a quick task read its date, add the widget. Replay it from Settings.
  - Little tips show up once, right where they help.
- Tasks
  - Late tasks turn red and say so, in the app, the widget and the notification.
  - Hold the bell for the notification's settings: which labels show up, and more.
  - Keep a label out of the notification, for daily routines.
  - Tasks without a label go above or below your labels, your choice.
- Notification
  - Redesigned: two tasks per line, a check box to tick them off, "Add task" right from it, and "Unpin".
  - Reminders come back quietly after an update or a restart.
- Groceries
  - Creating a store is quicker: usual names, a color, then straight to your list.
  - A + at the end of the store tabs adds another one.
- Everywhere
  - Smoother panels and progress bars.
  - Faster first launch, lighter saving.

## 1.1.0
- Tasks
  - Tasks can repeat: on a schedule, or a set time after you tick them off.
  - Break a task into steps and tick them off right from the list.
  - Type the date in a quick task: "Call Paul tomorrow 6pm".
- Reminders
  - New "Exact reminders" setting, for when your phone runs them late.
  - Reminders your phone held back get rescheduled instead of lost.
  - Fixed the reminder sound going missing after updates.
- Notes
  - Lock a note behind your fingerprint or screen lock.
  - Links are tappable now, and the editor has an "Open" button.
- Groceries
  - Type the quantity with the name: "2 kg apples", "Milk x3".
  - Add the same item twice and the quantities add up.
  - Cleaner suggestions, and store tabs that center themselves.
- Everywhere
  - Share things to the app from any other app.
  - Long-press the app icon for shortcuts.
  - Now in French too.

## 1.0.1
- Removed Google's encrypted dependency list from the APK.

## 1.0.0
- Hello World!
