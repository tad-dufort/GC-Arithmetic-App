package com.example.arithmeticapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.arithmeticapp.ui.theme.ArithmeticAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArithmeticAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        onStart = { level ->
                            startActivity(QuizActivity.newIntent(this@MainActivity, level))
                        },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

enum class Level(val label: String, val timeLimitSeconds: Int?) {
    LV1("Lv1", null),
    LV2("Lv2", 20),
    LV3("Lv3", 10);

    companion object {
        val Default = LV2

        /** Safe lookup, falls back to [Default] if the name is missing or unknown. */
        fun fromName(name: String?): Level =
            entries.firstOrNull { it.name == name } ?: Default
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onStart: (level: Level) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Defaults to Lv2 like the wireframe. Survives rotation.
    var selectedLevel by rememberSaveable { mutableStateOf(Level.Default) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_monochrome),
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer),
            modifier = Modifier
                .size(136.dp)
                .scale(1.4f),)

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Arithmetic App",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(48.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
        ) {
            Level.entries.forEachIndexed { index, level ->
                SegmentedButton(
                    selected = level == selectedLevel,
                    onClick = { selectedLevel = level },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = Level.entries.size),
                ) {
                    Text(text = level.label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { onStart(selectedLevel) },
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(text = "Start", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
    ArithmeticAppTheme {
        MainScreen(onStart = {})
    }
}
