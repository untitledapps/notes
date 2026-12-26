package app.untitlednotes.system

import androidx.annotation.VisibleForTesting
import app.untitlednotes.R
import io.github.untitledapps.kit.sound.SoundEffect
import io.github.untitledapps.kit.sound.Sounds as KitSounds

/** Notes' own sounds (see res/raw), played by the kit's player like its own. */
object Sounds {
    enum class Effect(override val res: Int, override val volume: Float) : SoundEffect {
        Shred(R.raw.shred, 0.26f),
        /** A refused action (turning off the last module). */
        Denied(R.raw.denied, 0.34f),
    }

    /** Tests: told of every sound asked for, played or not. */
    @VisibleForTesting
    internal var heard: ((SoundEffect) -> Unit)? = null

    fun play(effect: SoundEffect, rate: Float = 1f) {
        heard?.invoke(effect)
        KitSounds.play(effect, rate)
    }
}
