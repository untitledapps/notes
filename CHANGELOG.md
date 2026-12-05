# Changelog

Versions follow [Semantic Versioning](https://semver.org): MAJOR.MINOR.PATCH.
MAJOR changes break compatibility (e.g. the backup format), MINOR adds features, PATCH fixes bugs.
The version is set in `app/build.gradle.kts` (`appVersion`).

## 0.13.0
- The app now lives in the untitledapps organization on GitHub, and its Android identifier is
  io.github.untitledapps.notes. Android sees it as a new app: export a backup from the old one,
  import it here, then uninstall the old one. Widgets have to be added again.
- "Star on GitHub" in About opens github.com/untitledapps/notes.

## 0.12.4
- Settings: opening a section scrolls it into the middle of the screen (or its header to the top
  when it is taller than the screen).

## 0.12.3
- The "Confirm before deleting" option is gone: deleting takes one tap, with Undo right after and
  the trash for notes and tasks. Emptying the trash and deleting a store still ask twice.
- Shorter settings: no "?" on Style, and "Same item in every store" is now "Check off everywhere",
  without a second line.
- About: "Notes, tasks, groceries. That's it." under the name.
- "Sounds" is now "Sound effects", without the line under it.
- "Persistent notification" is now "Pin tasks to notifications", like the bell in Tasks.
- Shorter explanations behind the "?" of each setting.
- Widget settings look like the app's settings: same cards, rows, text sizes and colors, grouped
  in Content and Look, with a Save button at the bottom right.
- Data: "Back up now", "Export everything" and "Import a backup" have no line under them.

## 0.12.2
- Fixed: Settings no longer stops scrolling over the greyed options of a module that is off. A
  tap on one of them buzzes and does nothing else.
- Plainer wording in onboarding, the import warning, the label dialogs and these release notes.
- Fewer effects at once. Pages no longer shrink and fade while you swipe between tabs or stores,
  the bottom bar icons no longer wiggle, and lists play their entrance once instead of each time
  you come back from Settings or a note.
- "Confirm before deleting" is off by default; Undo and the trash already catch mistakes.
- Store tabs no longer show how many items are left, and the "Item count in tabs" option is gone.
- The quick task field shows a plain "Quick task…" instead of rolling through example tasks.
- Settings rows have no icons any more; section headers keep theirs.
- No sound when adding a note, task or item.
- Labels are deleted from their form only: dragging a label sorts it, and the bin is gone.
- About is centered: logo, name, a one-line description, version and author, then a "Star on
  GitHub" button and What's new / Licenses below it.
- Untitled Notes is now free software under the GPL-3.0.
- A small "?" next to a few settings (colors, style, confirm before deleting, persistent
  notification, same item in every store, automatic backup, keep deleted items) unfolds a short
  explanation under the option.

## 0.12.1
- Each module (Notes, Tasks, Groceries) is switched on and off at the top of its own Settings
  section. When a module is off, its options stay in the list, greyed out.
- Only one Settings section is open at a time.
- Styled and Custom colors get their style and contrast back, under Colors. "Default" is renamed
  "Material", the standard Material 3 palette.
- "Same item in every store" moved to Groceries and "Keep deleted items" to Data, so the Advanced
  section is gone. About is a card at the bottom of Settings, with "Show what's new" in it.
- Data rows say where backups go and how many are kept, that export makes one JSON file, that
  import replaces everything, and how many items are in the trash.
- Every widget has a Background choice (Plain or App, plus Note on a note widget), each with a
  dot of its color. A Tasks widget two cells wide leaves out labels and uses smaller text.

- Fixed: ticking a box on the Note widget could change the wrong character when the note started with
  blank lines or spaces.
- Fixed: two labels saved at the same moment could overwrite each other.
- Fixed: + or − on a grocery quantity with a very long number crashed the app.
- Fixed: "This evening" was offered as a reminder after 7 pm, when it could never ring.
- Fixed: a task or grocery item ticked just before switching tab could stay unticked.
- Fixed: deleting a label from its form didn't ask first when the label was in use. It does now, like
  the bin.
- Fixed: notes without a title showed a blank line or markdown marks in the trash, widget settings and
  undo bar. They show their first line of text.
- Fixed: "1 aisles" is now "1 aisle", and the trash says "Kept 6 months" instead of "Kept 180 days".
- Fixed: opening notification settings or adding a widget could crash on phones without those screens.
- Fixed: the licenses list had a library the app no longer uses and missed one it does.

- The app saves only what changed when it goes to the background, note cards render only
  the lines they show, and widgets work out their colors once per redraw.

## 0.11.3
- Note widget: the background can be plain, in the note's color or in the app's color.
- Tasks widget: two cells wide, a label shows as its emoji only (or not at all without one), so
  the task's text keeps its room; a bit less space after the check.
- Widgets: one row high, the header shows alone again (a sliver of the list peeked out below it).

## 0.11.2
- Widgets: the + really opens the add form (or a new note): the app showed the right tab, then
  stopped before opening it.
- Widgets: the list uses all the room under the header (a two-row widget only showed its header).
- Widgets: fixed parts left over from an earlier look (a count that stayed, a list or + that
  didn't come back): the list shows again on two-row widgets, narrow ones keep their title.
- Widgets: the + of Tasks scrolls back to the quick field before it takes the focus.
- Tasks widget: labels in their colored pill, like in the app; "Show labels" can turn them off.
- Labels: the bin shows where the hint is, so the sheet no longer jumps after deleting a label.
- Notes: a tap past the end of a list, checklist or quote line puts the cursor at the end of
  that line (it went to the start of the next one).

## 0.11.1
- Tasks widget: a task's labels show at the end of its line.
- Widgets: the + buttons open the add form (or a new note) once the app shows the right tab.
- Widgets: round checks are no longer cut off; a note no longer has big gaps between lines.
- Widgets two cells wide keep their title: the count is just the number, and the + is left out.
- Widgets: the count's pill is readable on a tinted background.
- Note widget: "Tinted background" is off by default, like the others.
- Widget settings: the opacity slider ticks (sound and vibration) like the app's sliders.

## 0.11.0
- One widget, "Untitled Notes", rewritten as a plain Android widget (no more Glance library):
  - It shows Tasks, Groceries or a Note, chosen when it is added (change it in its settings, from
    the launcher's "reconfigure" or Settings › Widgets, where each widget is named by what it shows).
  - Same header everywhere: title, count in a tonal pill, a + that opens the app ready to add, and a
    progress bar (a note with a checklist shows how much is checked).
  - Groceries lists every store with something to buy, one under the other, each under its name.
  - Round check boxes that animate the moment they are tapped; the list fades out at the bottom.
  - Colors follow the app's (Settings › Look), day and night; "Tinted background" on any widget.
  - Resize it freely: short shows the header, taller the whole list (it scrolls), large adds details.
  - The earlier widgets and pills already on a home screen keep working, but can no longer be added.
- Note widget: empty checklist lines are left out, blank lines no longer pile up.
- Fixed: in a note, the cursor couldn't move past a checkbox or bullet at the start of a line.
- Fixed: the Note widget showed checkboxes on lines that have none.
- Fixed: the wavy bars could keep waving forever.

## 0.10.0
- Groceries: a search button looks through every store at once; tap a result to open its store, or
  check it right there. Searches ignore accents ("creme" finds "Crème"), in Notes too.
- Groceries: new option "Same item in every store": putting an item in the cart checks it in your
  other stores too (Settings › Groceries).
- Groceries: the quantity stepper counts 0, 1, 2… with just the number (no more "×", no jump to 2).
- Tasks and Groceries say "No tasks yet" / "No items yet" when the list is empty, instead of
  "Nothing left to do".
- Empty screens balance their text so no word is left alone on the last line.
- Widgets rewritten as plain Android widgets (no more Glance library): the lists scroll and update
  right away, plus one-row pill widgets.
- Hidden screen: fewer, softer notes, and the name and version now show once the logo is complete.
- Groceries: an item put in the cart goes to the top of the cart, not the bottom.
- Groceries: "Add item" has a small − / + quantity stepper, like the item card; tap the number to
  type a unit ("500 g").
- Labels: hold a label and drag it onto the bin that appears below to delete it (a label in use asks
  first; its notes and tasks are kept).
- Settings: shortening "Keep deleted items" asks before it deletes items already in the trash.
- Tasks: the notification bell's pill no longer pushes the count onto two lines.
- A soft paper-slide sound when a task, note or grocery item is added.
- The wavy bars under Tasks and Groceries wave for a moment when the count changes, then lie flat.

## 0.9.1
- Fixed: the back gesture on the hidden screen closed the app.
- Sounds follow the media volume (the one changed most often).
- The label order is used everywhere: label pills on notes, tasks and in the editor follow it, and an
  item with several labels is listed under the label that comes first.
- Fixed: tapping several module switches at once could turn them all off and leave only Settings.
- Counts with capitals: "3 Tasks left", "5 Items to buy", "12 Notes".
- Tasks and Groceries titles: a Material 3 Expressive wavy bar shows how much is done; it waves while
  something is left and lies flat once everything is done. Notes shows its count in a pill.
- Groceries: the cart animation is gone. Each store pill now fills with its color as items go in the
  cart; the last one turns the count into a cookie-shaped check, with a bounce and the "ka-ching".
- New widget design: 2×1 widgets are true pills like the system's weather and battery widgets (Tasks:
  how many are left, the next task and a round check to complete it; Groceries: items left, the store
  and a progress bar). Larger widgets have very round corners, a progress bar under the title, round
  checks like in the app and a color dot per item; checked lines of a note are struck through.
- The hidden screen is now a night sky in your wallpaper's colors: stars drift out from the center and,
  one by one, settle into the Untitled logo, each with a soft note. Tap to scatter them. (No more tilt.)

## 0.9.0
- Widgets: the sound of a task or item checked from a widget now plays even when the app was closed.
- Widgets: checking a task or an item no longer lifts the widget (the launcher animated it like an app
  opening). Lists show what fits and "+ N more".
- Sounds play at the phone's notification volume; Settings only turns them on or off (no volume slider).
- Groceries: "Clear" in the cart works like Clear in Tasks (same button, tap twice, shredder, Undo).
- One "Confirm before deleting" option for the whole app instead of one per section.
- Labels: hold a label in the label popup and drag it to reorder (this order sorts the label groups in
  Notes and Tasks); held without moving, it opens for editing. The Settings › Labels page is gone.
- Modules: turn Notes, Tasks or Groceries on or off in Settings › Modules. A module turned off leaves
  the bottom bar, the swipe between tabs and Settings; its widgets say it is off and it adds nothing to
  the notifications or reminders. Its data is kept for when it comes back. The last module on can't
  be turned off: the row shakes, buzzes, plays a short "nope" and explains why.
- Groceries: putting the last item of a store in the cart sends a cart rolling across the screen in
  the store's color ("Everything's in the cart"), with a "ka-ching".
- Something is hidden in Settings › About. Keep tapping.
- Compose BOM 2026.12.00.

## 0.8.0
- Widgets: a note opened from the Note widget goes back to Notes (not the last tab used); the groceries
  widget opens on the store it shows; Tasks and Groceries widgets open the right tab even after the app
  was closed from recent apps.
- Widgets: tapping a task or an item no longer flashes the app or adds a second entry to recent apps,
  and plays the same sounds as in the app.
- New sounds: a task put back in the list, an item taken out of the cart.
- The task notification bell grows into a pill in the theme color (like Clear), says what changed,
  wiggles and folds back; no more popup.
- One + button style on every tab ("New note", "New task", "Add item"), folding into a + while scrolling.
- Quick task: tap an empty spot, scroll, swipe or close the keyboard to leave the field; while typing,
  a glow in the theme colors runs around its border.
- Note cards show their labels under the title, ringed so they stay visible on a note of the same color.
- Settings › Labels: all labels, drag to set the order of the label groups in Notes and Tasks, tap to
  edit, or create one. The label popup lists them in that order too.
- The favorite star is outlined like the other icons when off, filled in the note's color when on.
- Consistent motion: icons that change (bell, delete, Clear, star, check mark, add button) all pop the
  same way; Clear, delete and the bell share the same wiggle and the same 3-second timer.

## 0.7.0
- Widgets open reliably and on the right tab: each widget had shared one "open" link with the others,
  so they opened whichever tab was set last, and taps on the list rows did nothing.
- Widgets resize down to one row (2×1, like the weather or battery pills): the Untitled mark,
  "Open Tasks / Groceries / notes" and what is waiting.
- Widget settings: background opacity slider, text size, header on/off, tinted background; the
  groceries widget switches stores with ‹ › right on it. Fixed: the Note widget showed a store list.
- Labels have a color and an emoji (picked from the phone's emojis): a popup lists all labels to
  add or remove, create one, or long-press to edit / delete. Shown as rounded pills, also as list headers.
- The favorite star has the same shape on and off (only its color changes), everywhere.
- Quick task: the field's hint rolls through a few ideas and lights up when you type.
- Turning the task notification on or off plays a small animation (a notification flying into or out
  of the status bar) with Undo, instead of a toast.
- "3 tasks left" instead of "3 to do".

## 0.6.0
- Fixed: widgets swapped content (a Tasks widget showing groceries and back). The optimizer had merged
  the two widget classes into one; they are now kept apart.
- Widgets: tapping anywhere opens the app on the widget's own tab (Tasks or Groceries).
- Settings › Widgets: one row per widget on the home screen to change its theme, background and content,
  or buttons to add one (some launchers have no "reconfigure" option).
- New Note widget: one note on the home screen in its color, checklists checkable from there; tap to open it
  in the editor; choose the note in its settings (first favorite by default).
- Labels on notes and tasks: add them in the preview or the note editor (existing labels are suggested);
  lists are grouped by label with a header per label, labels show as small pills.
- Pinned notes are now Favorites, with a star.
- Elastic edges everywhere: pulling right on Notes or on a settings page bounces back, like pulling past
  the last store in Groceries.
- Confetti from the check box every time a task is completed, in shades of the task's color.
- The tabs' opening animation is softer and plays when the tab appears (it used to run hidden at start,
  and could be cut mid-way).
- Settings is in the bottom bar instead of a button on every tab.
- What's new shows after an update (default) or never; the "every launch" option is gone.

## 0.5.0
- Quick add in Tasks: type a task and press Enter, the field stays ready for the next one.
- New bottom bar: the selection pill follows your swipe and stretches like a drop between tabs,
  the selected icon pops and wiggles.
- Sliders tick (sound and vibration) on every step; the volume slider moves in 10% steps.
- Unit tests now run automatically before every release build (a failing test stops the build).
- Faster lists: tasks and notes are filtered and sorted only when they change.
- Smaller app: only English and French resources are kept, sounds at 22 kHz, unused libraries removed.
- No more vendor-specific wording: the app talks about Android in general.
- The sound generator script is in the repository (tools/synth_sounds.py).
- Now runs on Android 12 and newer (was Android 16+): notification permission, exact alarms and theme
  colors adapt to the version.
- Fixed: What's new did not show when opening the app. It now shows on each opening (fresh start or
  after 30 minutes away), not on a rotation or a quick trip to another app.
- Note cards round their corners while pressed.
- The + buttons grow into the add form instead of opening a sheet.
- Confetti when you check off the last task.
- The store list bounces when you pull past the last store.
- Counts under the titles roll like a counter when they change.
- Kotlin 2.5.0; Android lint passes with no warnings (fixed a few, e.g. the boot receiver now checks its action).

## 0.4.0
- Fixed: widgets showed "Can't show content" (check boxes refused the system's resource colors).
- Widgets adapt to their size (one line, list, list with notes / aisles) and have their own settings:
  theme (system, light, dark), translucent background, task notes, which store. Set when added,
  changeable later by long-pressing the widget.
- Trash: deleted notes and tasks are kept 30 days (Settings › Data › Trash), restore or delete for good.
- Automatic backup: every day to a folder you choose, keeps the last 7, plus "Back up now".
- Sound volume slider (Settings › General).
- Long-press and drag a task to reorder the list.
- Fixed: reminder chips jumped / flickered when choosing a preset.
- Automated tests: markdown rendering and editing, formatting bar, backup format, quantities (26 tests).
- WorkManager updated to 2.12.0; all other dependencies checked, already on their latest stable versions.
- Trash retention is a slider from 1 day to 1 year (Settings › Data), applied when you let go.
- What's new: this changelog opens at launch with the app logo and name (every launch, after updates
  or never, in Settings › About), and anytime from About › What's new.

## 0.3.2
- Fixed: going back from Settings, a note or any screen jumped to the Groceries tab.
- Fixed: tasks without a color showed red (reminders) or purple (task notification); they are neutral gray now.
- About: logo and version, credits, and an open source licenses screen.
- Bell button in the Tasks header to show / hide the task notification (asks permission if needed).
- Removed Live Alerts / Live Update promotion (and its setting and permission).
- Task notification redesigned as a checkable list: color dot, task, its note in the task color and a
  round button to complete it from the shade (first task when collapsed, up to 6 expanded, then "+ N more").
- Settings organized as drop-down sections (icon, summary, animated open / close).
- Swipe between pages even more sensitive (page changes after ~10% of a drag, or a flick).

## 0.3.1
- Task Live Alert (normal mode): artwork in the current task color and a colored dot moving along the progress bar.
- Removed the experimental music player style.
- Back navigation: the screen history survives Android recreating the app, and opening Tasks
  from the notification is no longer replayed later.
- Swiping between tabs and stores is more sensitive (a short swipe or flick is enough).
- Sounds are quieter, including the reminder sound.

## 0.3.0
- Fixed: home screen widgets stayed on "Loading" in optimized builds.
- Store tabs are rounded pills, the selected store filled with its color.
- Clearing several tasks: the shredder sheet blends all their colors.
- No sample stores; logo bands evenly spaced; onboarding logo without background.
- Wrapped lines of lists and quotes are indented under their text.
- Sounds (setting, muted in silent mode): task done, item checked, shredder, and a reminder notification sound.
- Task notification / Live Alert: progress bar with one colored segment per task, current task as the title,
  Done and Next buttons, tapping it opens the Tasks tab.
- Experimental "music player style": the task list as a media session, for Spotify-like Live Alert animations
  (next / previous switch tasks, play-pause = Done, artwork in the task color).

## 0.2.0
- Data saved on the phone (Room + DataStore), export / import of everything.
- Reminders with exact alarms, persistent task notification, Live Update option.
- Tasks and Groceries widgets, first launch onboarding, color source / style / contrast options.

## 0.1.0
- Design prototype: notes with live markdown, tasks, groceries per store, settings.
