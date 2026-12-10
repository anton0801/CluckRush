package com.cold.viper.hazel.xanth.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.cold.viper.hazel.xanth.R

/** Short effects through SoundPool, the workshop music loop through MediaPlayer. */
class SoundManager(private val context: Context) {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attributes).build()

    private val effects = mapOf(
        "tap" to R.raw.snd_tap,
        "move" to R.raw.snd_move,
        "merge" to R.raw.snd_merge,
        "chest" to R.raw.snd_chest,
        "error" to R.raw.snd_error,
        "cluck" to R.raw.snd_cluck,
        "win" to R.raw.snd_win,
        "voice-shine" to R.raw.snd_voice_shine,
        "voice-sparkle" to R.raw.snd_voice_sparkle,
        "voice-keeper" to R.raw.snd_voice_keeper,
        "voice-closer" to R.raw.snd_voice_closer,
        "voice-roll" to R.raw.snd_voice_roll,
        "voice-clever" to R.raw.snd_voice_clever,
    ).mapValues { (_, res) -> pool.load(context, res, 1) }

    private val streams = HashMap<String, Int>()
    private var music: MediaPlayer? = null

    fun play(name: String) {
        val id = effects[name] ?: return
        // Like the web version: replaying a sound restarts it instead of layering copies.
        streams[name]?.let(pool::stop)
        val volume = if (name.startsWith("voice-")) 0.64f else 0.45f
        streams[name] = pool.play(id, volume, volume, 1, 0, 1f)
    }

    fun stopEffects() {
        streams.values.forEach(pool::stop)
        streams.clear()
    }

    fun setMusic(playing: Boolean) {
        if (playing) {
            val player = music ?: MediaPlayer.create(context, R.raw.snd_workshop)?.apply {
                setAudioAttributes(attributes)
                isLooping = true
                setVolume(0.24f, 0.24f)
            }?.also { music = it }
            if (player != null && !player.isPlaying) player.start()
        } else {
            music?.takeIf { it.isPlaying }?.pause()
        }
    }

    fun release() {
        music?.release()
        music = null
        pool.release()
    }
}
