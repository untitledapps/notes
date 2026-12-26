package app.untitlednotes.screens

import app.untitlednotes.data.AppStore
import io.github.untitledapps.kit.theme.Accent

/** The same everyday content for every screenshot, so images only change when a screen does. */
object Samples {
    fun fill(store: AppStore) {
        // Robolectric keeps the app's data between tests in one run: start from nothing each time.
        store.notes.clear(); store.tasks.clear(); store.groceries.clear(); store.stores.clear()
        listOf(
            "Ideas for the weekend" to "Picnic by the lake if it’s sunny, otherwise the new exhibition downtown.",
            "Recipe: lemon pasta" to "- [x] Pasta\n- [ ] Lemons\n- [ ] Parmesan",
            "A rather long title that has to wrap on a small screen" to "Short body.",
        ).reversed().forEach { (title, body) ->
            val id = store.newNote()
            store.updateNote(id) { it.copy(title = title, body = body) }
        }
        listOf("Call the dentist", "Water the plants", "Send the quarterly report before Friday").reversed()
            .forEach { store.addTask(it, "", Accent(), null) }
        val market = store.addStore("Market")
        store.updateStore(market) { it.copy(accent = Accent.presets[2]) }
        listOf("2 kg potatoes", "Tomatoes", "6 eggs", "Olive oil").forEach { store.addGrocery(market, it, "", null) }
    }
}
