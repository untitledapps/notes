package app.untitlednotes.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import app.untitlednotes.R

/**
 * Short, quiet UI sounds (synthesized for the app, see res/raw). They follow the
 * "Sounds" setting and play at the media volume (the one people change most), like
 * game sounds; silent when the phone is on vibrate or silent.
 */
object Sounds {
    enum class Effect(val res: Int, val volume: Float) {
        TaskDone(R.raw.task_done, 0.32f),
        /** A completed task back in the list. */
        TaskUndone(R.raw.task_undone, 0.3f),
        ItemCheck(R.raw.item_check, 0.3f),
        /** An item taken out of the cart. */
        ItemUncheck(R.raw.item_uncheck, 0.28f),
        Shred(R.raw.shred, 0.26f),
        /** The last item of a store went in the cart. */
        Checkout(R.raw.checkout, 0.34f),
        /** A refused action (turning off the last module). */
        Denied(R.raw.denied, 0.34f),
        /** A bell note, pitched with [play]'s rate (the hidden logo screen). */
        Chime(R.raw.chime, 0.3f),
        /** The hidden screen: a star landing in the logo (pitched with [play]'s rate). */
        Star(R.raw.star, 0.11f),
        /** The hidden screen: a part of the logo is complete. */
        StarChord(R.raw.star_chord, 0.2f),
        /** The hidden screen: the stars scatter. */
        Sparkle(R.raw.sparkle, 0.26f),
        /** Slider step. */
        Tick(R.raw.tick, 0.4f),
    }

    private var pool: SoundPool? = null
    private val ids = HashMap<Effect, Int>()
    private val loaded = HashSet<Int>()
    /** Asked before its sample finished loading (a widget tap that just started the app). */
    private val waiting = HashSet<Int>()
    private lateinit var audio: AudioManager
    var enabled: () -> Boolean = { true }

    fun init(context: Context) {
        audio = context.getSystemService(AudioManager::class.java)
        val p = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        p.setOnLoadCompleteListener { pool, id, status ->
            if (status != 0) return@setOnLoadCompleteListener
            val play = synchronized(this) { loaded.add(id); waiting.remove(id) }
            if (play) Effect.entries.firstOrNull { ids[it] == id }?.let { pool.play(id, it.volume, it.volume, 1, 0, 1f) }
        }
        Effect.entries.forEach { ids[it] = p.load(context, it.res, 1) }
        pool = p
    }

    /** [rate] 0.5 … 2 changes the pitch (2 = one octave up); only applied once the sample is loaded. */
    fun play(effect: Effect, rate: Float = 1f) {
        if (!enabled() || !::audio.isInitialized || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val id = ids[effect] ?: return
        val ready = synchronized(this) { (id in loaded).also { if (!it) waiting.add(id) } }
        if (ready) pool?.play(id, effect.volume, effect.volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }
}
