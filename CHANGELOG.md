# Changelog

Versions follow [Semantic Versioning](https://semver.org): MAJOR.MINOR.PATCH.
MAJOR changes break compatibility (e.g. the backup format), MINOR adds features, PATCH fixes bugs.
The version is set in `app/build.gradle.kts` (`appVersion`).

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
