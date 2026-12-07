package com.example.arithmeticapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.arithmeticapp.ui.theme.ArithmeticAppTheme
import kotlinx.coroutines.launch

class QuizActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_LEVEL = "com.example.arithmeticapp.extra.LEVEL"
        fun newIntent(context: Context, level: Level): Intent =
            Intent(context, QuizActivity::class.java).putExtra(EXTRA_LEVEL, level.name)
    }

    private val viewModel: QuizViewModel by viewModels()
    private lateinit var sounds: QuizSounds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        sounds = QuizSounds(this)
        viewModel.start(Level.fromName(intent.getStringExtra(EXTRA_LEVEL)))

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect { sounds.play(it) }
            }
        }

        setContent {
            ArithmeticAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (viewModel.isFinished) {
                        ResultScreen(
                            score = viewModel.score,
                            onDone = { finish() },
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
                            modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        sounds.release()
        super.onDestroy()
    }
}
