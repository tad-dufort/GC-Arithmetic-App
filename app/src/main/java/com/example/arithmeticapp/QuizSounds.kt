package com.example.arithmeticapp

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class QuizSounds(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val correctId = pool.load(context, R.raw.correct, 1)
    private val incorrectId = pool.load(context, R.raw.incorrect, 1)

    fun play(event: QuizEvent) {
        val id = if (event == QuizEvent.Correct) correctId else incorrectId
        pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()
}
