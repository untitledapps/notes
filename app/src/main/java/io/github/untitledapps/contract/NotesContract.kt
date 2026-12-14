package io.github.untitledapps.contract

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri

/**
 * How other Untitled apps read and act on Untitled Notes data. Self-contained on purpose:
 * copy this file as-is (same package) into the other app, so both sides always agree.
 *
 * Access is limited to apps signed with the same key, through a signature permission:
 * - [PERMISSION] for release builds, [PERMISSION_DEBUG] for debug builds (signed with the
 *   debug key, they only pair with each other; one name for both would make Android refuse to
 *   install a debug build next to a release one).
 * - Both apps declare it, so the install order doesn't matter:
 *   `<permission android:name="…" android:protectionLevel="signature" />`
 *   and the client also asks for it: `<uses-permission android:name="…" />`.
 * - The client lists the package in `<queries>` (Android 11+ package visibility):
 *   `<package android:name="io.github.untitledapps.notes" />` (and the `.debug` one).
 *
 * Reading: query [searchUri] or [recentUri]; rows have the columns of [Items].
 * Refreshing: register a ContentObserver on [contentUri] with notifyForDescendants = true;
 * it fires a moment after any note, task, grocery or theme change.
 * Writing: insert [Insert] values into [PATH_NOTES], [PATH_TASKS] or [PATH_GROCERIES] (the new
 * item's URI comes back), update a task's or grocery's [Items.DONE] through its [itemUri].
 * Counting: query [PATH_SUMMARY] (late tasks, today's, groceries left) and [PATH_STORES].
 * Opening: start [openIntent] for an item, [newIntent] for the app's own "new" screen.
 * What is on: [PATH_INFO] says which sections (notes, tasks, groceries) are turned on.
 *
 * Versions: each app updates on its own, so either side may be older than the other.
 * - [VERSION] goes up by one whenever something is added here. Read the installed app's with
 *   [installedVersion] and only use what that version has (each addition says "Since N").
 * - Only additions, never changes: a column, path, parameter or value is never renamed, removed
 *   or given another meaning. Something that must change gets a new name instead.
 * - Clients: read columns by name (`getColumnIndex`, -1 when the app is older) and skip
 *   unknown values ([TYPE_NOTE]… may gain siblings). Untitled Notes ignores parameters it
 *   doesn't know, and unknown types in [PARAM_TYPES].
 */
object NotesContract {
    const val PACKAGE = "io.github.untitledapps.notes"
    const val PACKAGE_DEBUG = "$PACKAGE.debug"

    /** This file's version. See "Versions" above. 1: first release (Untitled Notes 1.4.0). */
    const val VERSION = 1

    const val PERMISSION = "io.github.untitledapps.permission.ACCESS_DATA"
    const val PERMISSION_DEBUG = "io.github.untitledapps.permission.ACCESS_DATA_DEBUG"

    /** Each build has its own: `io.github.untitledapps.notes.data`, `….notes.debug.data`. */
    fun authority(pkg: String = PACKAGE): String = "$pkg.data"

    fun contentUri(pkg: String = PACKAGE): Uri = Uri.parse("content://${authority(pkg)}")

    /** Search: `search?q=…&limit=…&types=note,task`. Case and accents are ignored. */
    const val PATH_SEARCH = "search"
    /** The latest items, for an empty query: `recent?limit=…&types=…` ([PARAM_LIMIT] per type). */
    const val PATH_RECENT = "recent"
    const val PATH_NOTES = "notes"
    const val PATH_TASKS = "tasks"
    const val PATH_GROCERIES = "groceries"
    /** One row: the app's theme and colors (columns of [Theme]), read-only. */
    const val PATH_THEME = "theme"
    /** One row: the installed app's contract and app versions, sections on (columns of [Info]). */
    const val PATH_INFO = "info"
    /** One row: counts for a badge or a line (columns of [Summary]), read-only. */
    const val PATH_SUMMARY = "summary"
    /** The stores, in the app's order (columns of [Stores]), read-only. Empty when groceries are off. */
    const val PATH_STORES = "stores"

    const val PARAM_QUERY = "q"
    /** Search: rows in all (default 20). Recent: rows per type (default 5). At most 100. */
    const val PARAM_LIMIT = "limit"
    /** Comma-separated [TYPE_NOTE], [TYPE_TASK], [TYPE_GROCERY]; all by default. */
    const val PARAM_TYPES = "types"

    const val TYPE_NOTE = "note"
    const val TYPE_TASK = "task"
    const val TYPE_GROCERY = "grocery"

    /**
     * Columns of a search or recent row. Items of a section turned off in the app are left out.
     * Locked notes: title only (they match on their title; [Items.SNIPPET] is null).
     */
    object Items {
        /** Row number in this result (for adapters), not an item id. */
        const val ROW_ID = "_id"
        /** The item's id in Untitled Notes, for [itemUri] and [openIntent]. */
        const val ITEM_ID = "item_id"
        /** [TYPE_NOTE], [TYPE_TASK] or [TYPE_GROCERY]. */
        const val TYPE = "type"
        /** Note title (its first line if untitled; empty for an untitled locked note), task text, grocery name. */
        const val TITLE = "title"
        /** Where the query was found in a note, else its start; a task's detail; a grocery's quantity. Null if none. */
        const val SNIPPET = "snippet"
        /** Epoch millis: a note's last edit, a task's completion, a grocery's time in the cart. Null if none. */
        const val UPDATED_AT = "updated_at"
        /** 1/0: task done, grocery in the cart. Null for notes. */
        const val DONE = "done"
        /** A note's or task's first label, a grocery's store. Null if none. */
        const val LIST_NAME = "list_name"
        /** 1 for a locked note, else 0. */
        const val LOCKED = "locked"
        /** ARGB int of the item's color in the app (a grocery: its store's). Null when it has none. */
        const val COLOR = "color"
        /** 1 for a favorite note, else 0. */
        const val FAVORITE = "favorite"
        /** Epoch millis of a task's time reminder. Null if none. */
        const val REMINDER_AT = "reminder_at"
        /** 1 when a task's reminder repeats, else 0. */
        const val REPEATS = "repeats"
        /** Steps of a task: how many are done, and how many in all (0 when it has none). */
        const val STEPS_DONE = "steps_done"
        const val STEPS_TOTAL = "steps_total"
        /** A note's or task's reminder by place (a grocery: its store's): the place's name. Null if none. */
        const val PLACE_NAME = "place_name"
        /** [PLACE_ARRIVE] or [PLACE_LEAVE]; null without a place. */
        const val PLACE_TRIGGER = "place_trigger"
        /** The place's center (degrees) and radius (meters). Null without a place. */
        const val PLACE_LAT = "place_lat"
        const val PLACE_LON = "place_lon"
        const val PLACE_RADIUS = "place_radius"
        /** 1 when it rings at every visit, 0 when once (then it goes away). */
        const val PLACE_EVERY_VISIT = "place_every_visit"
        /**
         * 1 while the phone is inside the place's circle, as Untitled Notes last saw it (it rings
         * the reminders itself; a client only shows it). Observers hear about each way in or out.
         */
        const val PLACE_HERE = "place_here"

        val ALL = arrayOf(
            ROW_ID, ITEM_ID, TYPE, TITLE, SNIPPET, UPDATED_AT, DONE, LIST_NAME, LOCKED,
            COLOR, FAVORITE, REMINDER_AT, REPEATS, STEPS_DONE, STEPS_TOTAL, PLACE_NAME, PLACE_TRIGGER,
            PLACE_LAT, PLACE_LON, PLACE_RADIUS, PLACE_EVERY_VISIT, PLACE_HERE,
        )
    }

    const val PLACE_ARRIVE = "arrive"
    const val PLACE_LEAVE = "leave"

    /** Columns of the [PATH_INFO] row. */
    object Info {
        /** The installed app's [VERSION]. */
        const val CONTRACT_VERSION = "contract_version"
        /** Its version name ("1.4.0") and code. */
        const val APP_VERSION = "app_version"
        const val APP_VERSION_CODE = "app_version_code"

        /** 1/0: whether each section is turned on in the app. A section off has no rows and takes no inserts. */
        const val NOTES_ON = "notes_on"
        const val TASKS_ON = "tasks_on"
        const val GROCERIES_ON = "groceries_on"

        val ALL = arrayOf(CONTRACT_VERSION, APP_VERSION, APP_VERSION_CODE, NOTES_ON, TASKS_ON, GROCERIES_ON)
    }

    /** Columns of the [PATH_SUMMARY] row. Counts of a section turned off are 0. */
    object Summary {
        /** Tasks to do whose time reminder has passed. */
        const val TASKS_LATE = "tasks_late"
        /** Tasks to do with a time reminder later today. */
        const val TASKS_TODAY = "tasks_today"
        /** All tasks to do. */
        const val TASKS_LEFT = "tasks_left"
        /** Grocery items not in the cart yet, all stores. */
        const val GROCERIES_LEFT = "groceries_left"
        const val NOTES = "notes"

        val ALL = arrayOf(TASKS_LATE, TASKS_TODAY, TASKS_LEFT, GROCERIES_LEFT, NOTES)
    }

    /** Columns of a [PATH_STORES] row. */
    object Stores {
        const val ROW_ID = "_id"
        /** For [Insert.STORE_ID]. */
        const val STORE_ID = "store_id"
        const val NAME = "name"
        /** ARGB int, null when it has no color. */
        const val COLOR = "color"
        /** Items not in the cart yet. */
        const val ITEMS_LEFT = "items_left"
        /** Its reminder by place, as in [Items.PLACE_NAME] and [Items.PLACE_TRIGGER]. */
        const val PLACE_NAME = "place_name"
        const val PLACE_TRIGGER = "place_trigger"
        /** 1 while the phone is at the store, as in [Items.PLACE_HERE]. */
        const val PLACE_HERE = "place_here"

        val ALL = arrayOf(ROW_ID, STORE_ID, NAME, COLOR, ITEMS_LEFT, PLACE_NAME, PLACE_TRIGGER, PLACE_HERE)
    }

    /** Values for an insert. */
    object Insert {
        /** Notes: the body. Tasks: the task, read like the app's quick field ("Call Paul tomorrow 6pm" sets a reminder). */
        const val TEXT = "text"
        /** Notes only, optional. */
        const val TITLE = "title"
        /** Groceries only, optional: the store ([Stores.STORE_ID]); the first store by default. */
        const val STORE_ID = "store_id"
        /** Groceries only, optional: "2 kg". A quantity typed in [TEXT] ("2 kg apples") works too. */
        const val QUANTITY = "quantity"
    }

    /** Columns of the [PATH_THEME] row. */
    object Theme {
        /** "system", "light" or "dark". */
        const val MODE = "theme_mode"
        /** "system" (Material You), "wallpaper_styled" (wallpaper color + [PALETTE_STYLE]), "custom" ([SEED_COLOR] + style), "baseline". */
        const val COLOR_SOURCE = "color_source"
        /** ARGB int of the color picked in the app (used when [COLOR_SOURCE] is "custom"). */
        const val SEED_COLOR = "seed_color"
        /** "tonal_spot", "vibrant", "expressive", "neutral", "monochrome", "fidelity", "content", "rainbow", "fruit_salad". */
        const val PALETTE_STYLE = "palette_style"
        /** 0.0 standard, 0.5 medium, 1.0 high. */
        const val CONTRAST = "contrast"
        /** 1 when dark mode uses pure black surfaces. */
        const val PURE_BLACK = "pure_black"

        val ALL = arrayOf(MODE, COLOR_SOURCE, SEED_COLOR, PALETTE_STYLE, CONTRAST, PURE_BLACK)
    }

    /** The activity [openIntent] starts; it needs the permission too. */
    const val OPEN_ACTIVITY = "app.untitlednotes.integration.OpenActivity"

    /**
     * The contract version of the Untitled Notes installed as [pkg]: 0 when it can't be reached
     * (not installed, too old, or not signed with the same key). Ask again after it updates
     * (ACTION_PACKAGE_REPLACED), or on each start.
     */
    fun installedVersion(resolver: ContentResolver, pkg: String = PACKAGE): Int = runCatching {
        resolver.query(contentUri(pkg).buildUpon().appendPath(PATH_INFO).build(), null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(Info.CONTRACT_VERSION)
            if (i >= 0 && c.moveToFirst()) c.getInt(i) else 0
        } ?: 0
    }.getOrDefault(0)

    fun searchUri(query: String, limit: Int = 20, pkg: String = PACKAGE): Uri =
        contentUri(pkg).buildUpon().appendPath(PATH_SEARCH)
            .appendQueryParameter(PARAM_QUERY, query)
            .appendQueryParameter(PARAM_LIMIT, limit.toString())
            .build()

    fun recentUri(limit: Int = 5, pkg: String = PACKAGE): Uri =
        contentUri(pkg).buildUpon().appendPath(PATH_RECENT)
            .appendQueryParameter(PARAM_LIMIT, limit.toString())
            .build()

    /** `content://…/notes/42`: a [TYPE_NOTE], [TYPE_TASK] or [TYPE_GROCERY] item. */
    fun itemUri(type: String, id: Long, pkg: String = PACKAGE): Uri =
        contentUri(pkg).buildUpon().appendPath(pathOf(type)).appendPath(id.toString()).build()

    /**
     * Opens the item in Untitled Notes: a note in the editor (a locked one asks to unlock), a
     * task's card on the Tasks tab, a grocery's store. Start it from an activity, or add
     * FLAG_ACTIVITY_NEW_TASK.
     */
    fun openIntent(type: String, id: Long, pkg: String = PACKAGE): Intent =
        Intent(Intent.ACTION_VIEW, itemUri(type, id, pkg)).setClassName(pkg, OPEN_ACTIVITY)

    /**
     * Opens the app's own screen to write a new note, a new task, or a grocery item (in the store
     * shown last). Start it from an activity, or add FLAG_ACTIVITY_NEW_TASK.
     */
    fun newIntent(type: String, pkg: String = PACKAGE): Intent =
        Intent(Intent.ACTION_INSERT, contentUri(pkg).buildUpon().appendPath(pathOf(type)).build()).setClassName(pkg, OPEN_ACTIVITY)

    fun pathOf(type: String): String = when (type) {
        TYPE_NOTE -> PATH_NOTES
        TYPE_TASK -> PATH_TASKS
        TYPE_GROCERY -> PATH_GROCERIES
        else -> throw IllegalArgumentException("Unknown type: $type")
    }
}
