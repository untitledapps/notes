package app.untitlednotes.ui.components

import androidx.compose.runtime.saveable.Saver
import app.untitlednotes.data.AppJson
import kotlinx.serialization.KSerializer

/** Keeps through a screen turn what a Bundle can't hold as it is. */
internal fun <T> jsonSaver(type: KSerializer<T>) = Saver<T, String>(save = { AppJson.encodeToString(type, it) }, restore = { AppJson.decodeFromString(type, it) })
