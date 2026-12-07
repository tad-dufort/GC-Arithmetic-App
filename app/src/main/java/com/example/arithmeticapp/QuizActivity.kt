package com.example.arithmeticapp

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.example.arithmeticapp.ui.theme.ArithmeticAppTheme
import com.example.arithmeticapp.ui.theme.extendedColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Activity
// ---------------------------------------------------------------------------

class QuizActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_LEVEL = "com.example.arithmeticapp.extra.LEVEL"

        /** Build the intent to launch the quiz at the given level. */
        fun newIntent(context: Context, level: Level): Intent =
            Intent(context, QuizActivity::class.java).putExtra(EXTRA_LEVEL, level.name)
    }

    private val viewModel: QuizViewModel by viewModels()
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<QuizEvent, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Sounds live in res/raw: correct.wav and incorrect.wav (incorrect also plays on time-up)
        soundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
            .also { pool ->
                val incorrectId = pool.load(this, R.raw.incorrect, 1)
                soundIds[QuizEvent.Correct] = pool.load(this, R.raw.correct, 1)
                soundIds[QuizEvent.Incorrect] = incorrectId
                soundIds[QuizEvent.TimeUp] = incorrectId
            }
        viewModel.start(Level.fromName(intent.getStringExtra(EXTRA_LEVEL)))

        // Sound events from the ViewModel
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect { playSound(it) }
            }
        }

        setContent {
            ArithmeticAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (viewModel.isFinished) {
                        ResultScreen(
                            score = viewModel.score,
                            onDone = { finish() }, // back to MainActivity
                            modifier = Modifier.padding(innerPadding),
                        )
                    } else {
                        QuestionScreen(
                            questionNumber = viewModel.index + 1,
                            total = viewModel.questions.size,
                            question = viewModel.current,
                            input = viewModel.input,
                            feedback = viewModel.feedback,
                            timeLeftMs = viewModel.timeLeftMs,
                            timeLimitMs = viewModel.timeLimitMs,
                            onDigit = viewModel::onDigit,
                            onDelete = viewModel::onDelete,
                            onSubmit = viewModel::onSubmit,
                            // Keypad handles the bottom inset itself, so only pad the top
                            modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        soundPool?.release()
        soundPool = null
        soundIds.clear()
        super.onDestroy()
    }

    private fun playSound(event: QuizEvent) {
        val id = soundIds[event] ?: return
        soundPool?.play(id, 1f, 1f, 1, 0, 1f) // left vol, right vol, priority, loop, rate
    }
}

// ---------------------------------------------------------------------------
// State (survives rotation)
// ---------------------------------------------------------------------------

enum class Feedback { None, Correct, Incorrect, TimedOut }

/** One-off events for the UI layer (used to play sounds). */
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

    /** Per-question time limit for the current level; 0 means no timer. */
    val timeLimitMs: Long get() = (level.timeLimitSeconds ?: 0) * 1000L

    val isFinished: Boolean get() = questions.isNotEmpty() && index >= questions.size
    val current: Question get() = questions[index]

    /** Called from onCreate; only the first call does anything. */
    fun start(level: Level) {
        if (started) return
        started = true
        this.level = level
        restart()
    }

    private fun restart() {
        // TODO: use `level` to scale the number ranges / operators in generateQuestions
        questions = generateQuestions().map { it.toQuestion() }
        index = 0
        score = 0
        input = ""
        feedback = Feedback.None
        startTimer()
    }

    fun onDigit(digit: Char) {
        if (feedback != Feedback.None || input.length >= MAX_DIGITS) return
        input = if (input == "0") digit.toString() else input + digit // no leading zeros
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

    /** Counts down for the current question; running out counts as incorrect. */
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

    /** Show the result, fire the sound event, then move to the next question. */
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
        const val FEEDBACK_MS = 1200L // how long correct / incorrect stays on screen
    }
}

// ---------------------------------------------------------------------------
// Question model (built from your Array<Any> triples)
// ---------------------------------------------------------------------------

data class Question(val a: Int, val op: Char, val b: Int) {
    val answer: Int = when (op) {
        '+' -> a + b
        '-' -> a - b
        '*' -> a * b
        else -> a / b
    }

    val text: String
        get() {
            val symbol = when (op) {
                '-' -> '−'
                '*' -> '×'
                '/' -> '÷'
                else -> op
            }
            return "$a $symbol $b = ?"
        }
}

private fun Array<Any>.toQuestion() = Question(this[0] as Int, this[1] as Char, this[2] as Int)

// ---------------------------------------------------------------------------
// UI
// ---------------------------------------------------------------------------

@Composable
fun QuestionScreen(
    questionNumber: Int,
    total: Int,
    question: Question,
    input: String,
    feedback: Feedback,
    timeLeftMs: Long,
    timeLimitMs: Long,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Question + answer box, centred in the space above the keypad
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Question $questionNumber of $total",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (timeLimitMs > 0) {
                Spacer(Modifier.height(12.dp))
                TimerBar(timeLeftMs = timeLeftMs, timeLimitMs = timeLimitMs)
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = question.text,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            AnswerBox(input = input, feedback = feedback)
            Spacer(Modifier.height(16.dp))
            FeedbackBadge(feedback = feedback, answer = question.answer)
        }

        Keypad(
            enabled = feedback == Feedback.None,
            canSubmit = input.isNotEmpty(),
            onDigit = onDigit,
            onDelete = onDelete,
            onSubmit = onSubmit,
        )
    }
}

@Composable
private fun AnswerBox(input: String, feedback: Feedback) {
    val colors = MaterialTheme.colorScheme
    val extended = MaterialTheme.extendedColors

    val container = when (feedback) {
        Feedback.None -> colors.surfaceContainerHigh
        Feedback.Correct -> extended.correct.copy(alpha = 0.2f)
        Feedback.Incorrect, Feedback.TimedOut -> extended.incorrect.copy(alpha = 0.2f)
    }
    val content = when (feedback) {
        Feedback.None -> if (input.isEmpty()) colors.onSurfaceVariant else colors.onSurface
        Feedback.Correct -> extended.correct
        Feedback.Incorrect, Feedback.TimedOut -> extended.incorrect
    }
    Box(
        modifier = Modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .height(88.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = input.ifEmpty { "…" },
            style = MaterialTheme.typography.displayMedium,
            color = content,
        )
    }
}

@Composable
private fun FeedbackBadge(feedback: Feedback, answer: Int) {
    val extended = MaterialTheme.extendedColors
    val isCorrect = feedback == Feedback.Correct
    val color = if (isCorrect) extended.correct else extended.incorrect

    // Fixed height so the layout doesn't jump when the badge appears
    Column(
        modifier = Modifier.height(128.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = feedback != Feedback.None,
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = ExitTransition.None,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.2f)), // soft tint, same as the answer box
                    contentAlignment = Alignment.Center,
                ) {
                    ResultMark(
                        correct = isCorrect,
                        color = color,
                        modifier = Modifier.size(88.dp),
                    )
                }
                if (!isCorrect) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (feedback == Feedback.TimedOut) {
                            "Time's up! Answer: $answer"
                        } else {
                            "Answer: $answer"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A tick or a cross drawn with rounded strokes, scaled to whatever size it's given. */
@Composable
private fun ResultMark(correct: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        if (correct) {
            val tick = Path().apply {
                moveTo(w * 0.30f, w * 0.52f)
                lineTo(w * 0.44f, w * 0.66f)
                lineTo(w * 0.71f, w * 0.36f)
            }
            drawPath(tick, color, style = stroke)
        } else {
            drawLine(
                color, Offset(w * 0.35f, w * 0.35f), Offset(w * 0.65f, w * 0.65f),
                strokeWidth = stroke.width, cap = StrokeCap.Round,
            )
            drawLine(
                color, Offset(w * 0.65f, w * 0.35f), Offset(w * 0.35f, w * 0.65f),
                strokeWidth = stroke.width, cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun TimerBar(timeLeftMs: Long, timeLimitMs: Long) {
    val fraction = (timeLeftMs.toFloat() / timeLimitMs).coerceIn(0f, 1f)
    // Turns red for the last quarter of the time
    val color = if (fraction <= 0.25f) {
        MaterialTheme.extendedColors.incorrect
    } else {
        MaterialTheme.colorScheme.primary
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${ceil(timeLeftMs / 1000.0).toInt()}s",
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

@Composable
private fun Keypad(
    enabled: Boolean,
    canSubmit: Boolean,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        color = colors.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding() // keeps the keys clear of the gesture bar
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            listOf("123", "456", "789").forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { digit ->
                        KeyButton(
                            label = digit.toString(),
                            onClick = { onDigit(digit) },
                            enabled = enabled,
                            container = colors.secondaryContainer,
                            content = colors.onSecondaryContainer,
                            textStyle = MaterialTheme.typography.headlineMedium,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KeyButton(
                    label = "Delete",
                    onClick = onDelete,
                    enabled = enabled,
                    container = colors.surfaceContainerHighest,
                    content = colors.onSurfaceVariant,
                    textStyle = MaterialTheme.typography.labelLarge,
                )
                KeyButton(
                    label = "0",
                    onClick = { onDigit('0') },
                    enabled = enabled,
                    container = colors.secondaryContainer,
                    content = colors.onSecondaryContainer,
                    textStyle = MaterialTheme.typography.headlineMedium,
                )
                KeyButton(
                    label = "Submit",
                    onClick = onSubmit,
                    enabled = enabled && canSubmit,
                    container = colors.primary,
                    content = colors.onPrimary,
                    textStyle = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun RowScope.KeyButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    container: Color,
    content: Color,
    textStyle: androidx.compose.ui.text.TextStyle,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .weight(1f)
            .height(68.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(text = label, style = textStyle)
    }
}

@Composable
fun ResultScreen(
    score: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Score:",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "$score",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(Modifier.height(48.dp))

        Button(
            onClick = onDone,
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(text = "Main menu", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuestionScreenPreview() {
    ArithmeticAppTheme {
        QuestionScreen(
            questionNumber = 3,
            total = 10,
            question = Question(1, '+', 2),
            input = "3",
            feedback = Feedback.None,
            timeLeftMs = 12_000,
            timeLimitMs = 20_000,
            onDigit = {},
            onDelete = {},
            onSubmit = {},
        )
    }
}

// ---------------------------------------------------------------------------
// Question generation (yours, unchanged)
// ---------------------------------------------------------------------------

fun generateQuestions(count: Int = 10): List<Array<Any>> {
    return List(count) {
        when (Random.nextInt(4)) { // 0 = +, 1 = -, 2 = *, 3 = /
            0 -> arrayOf<Any>(Random.nextInt(0, 13), '+', Random.nextInt(0, 13))
            1 -> {
                val n1 = Random.nextInt(0, 13)
                arrayOf<Any>(n1, '-', Random.nextInt(0, n1 + 1))
            }
            2 -> arrayOf<Any>(Random.nextInt(0, 13), '*', Random.nextInt(0, 13))
            else -> {
                val n2 = Random.nextInt(1, 13)
                val answer = Random.nextInt(0, 13)
                arrayOf<Any>(n2 * answer, '/', n2)
            }
        }
    }
}
