package com.example.arithmeticapp

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

enum class Feedback { None, Correct, Incorrect, TimedOut }

enum class QuizEvent { Correct, Incorrect, TimeUp }

class QuizViewModel : ViewModel() {
    private var level = Level.Default
    private var started = false
    private var timerJob: Job? = null

    private val _events = MutableSharedFlow<QuizEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<QuizEvent> = _events.asSharedFlow()

    var questions by mutableStateOf<List<Question>>(emptyList())
        private set
    var index by mutableIntStateOf(0)
        private set
    var input by mutableStateOf("")
        private set
    var score by mutableIntStateOf(0)
        private set
    var feedback by mutableStateOf(Feedback.None)
        private set
    var timeLeftMs by mutableLongStateOf(0L)
        private set

    val timeLimitMs: Long get() = (level.timeLimitSeconds ?: 0) * 1000L

    val isFinished: Boolean get() = questions.isNotEmpty() && index >= questions.size
    val current: Question get() = questions[index]

    fun start(level: Level) {
        if (started) return
        started = true
        this.level = level
        restart()
    }

    private fun restart() {
        questions = generateQuestions()
        index = 0
        score = 0
        input = ""
        feedback = Feedback.None
        startTimer()
    }

    fun onDigit(digit: Char) {
        if (feedback != Feedback.None || input.length >= MAX_DIGITS) return
        input = if (input == "0") digit.toString() else input + digit
    }

    fun onDelete() {
        if (feedback != Feedback.None) return
        input = input.dropLast(1)
    }

    fun onSubmit() {
        if (input.isEmpty() || feedback != Feedback.None || isFinished) return
        timerJob?.cancel()
        val correct = input.toInt() == current.answer
        if (correct) score++
        resolve(if (correct) Feedback.Correct else Feedback.Incorrect)
    }

    private fun startTimer() {
        timerJob?.cancel()
        val limit = timeLimitMs
        if (limit == 0L) return
        timeLeftMs = limit
        timerJob = viewModelScope.launch {
            val deadline = SystemClock.elapsedRealtime() + limit
            while (true) {
                val left = deadline - SystemClock.elapsedRealtime()
                if (left <= 0) break
                timeLeftMs = left
                delay(50)
            }
            timeLeftMs = 0
            resolve(Feedback.TimedOut)
        }
    }

    private fun resolve(result: Feedback) {
        feedback = result
        _events.tryEmit(
            when (result) {
                Feedback.Correct -> QuizEvent.Correct
                Feedback.TimedOut -> QuizEvent.TimeUp
                else -> QuizEvent.Incorrect
            }
        )
        viewModelScope.launch {
            delay(FEEDBACK_MS)
            index++
            input = ""
            feedback = Feedback.None
            if (!isFinished) startTimer()
        }
    }

    private companion object {
        const val MAX_DIGITS = 4
        const val FEEDBACK_MS = 1200L
    }
}
