package com.example.arithmeticapp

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.arithmeticapp.ui.theme.ArithmeticAppTheme
import com.example.arithmeticapp.ui.theme.extendedColors
import kotlin.math.ceil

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
                        .background(color.copy(alpha = 0.2f)),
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
                .navigationBarsPadding()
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
    textStyle: TextStyle,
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
