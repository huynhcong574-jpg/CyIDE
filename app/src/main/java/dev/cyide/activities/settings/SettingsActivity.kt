package dev.cyide.activities.settings

import dev.cyide.ui.CyIdeTheme
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cyide.app.BuildConfig

object EditorSettings {
    private const val PREFS_NAME = "love2d_editor_prefs"
    private const val KEY_FONT_SIZE = "font_size"
    private const val KEY_WORD_WRAP = "word_wrap"
    private const val KEY_LINE_NUMBERS = "line_numbers"

    fun getFontSize(context: Context): Float =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getFloat(KEY_FONT_SIZE, 14f)

    fun setFontSize(context: Context, size: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_FONT_SIZE, size).apply()
    }

    fun isWordWrap(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_WORD_WRAP, false)

    fun setWordWrap(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_WORD_WRAP, enabled).apply()
    }

    fun showLineNumbers(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_LINE_NUMBERS, true)

    fun setLineNumbers(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_LINE_NUMBERS, enabled).apply()
    }
}

class SettingsActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CyIdeTheme {
                var fontSize by remember { mutableFloatStateOf(EditorSettings.getFontSize(this)) }
                var wordWrap by remember { mutableStateOf(EditorSettings.isWordWrap(this)) }
                var lineNumbers by remember { mutableStateOf(EditorSettings.showLineNumbers(this)) }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Settings") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        )
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Editor Font Size: ${fontSize.toInt()}sp", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = fontSize,
                            onValueChange = {
                                fontSize = it
                                EditorSettings.setFontSize(this@SettingsActivity, it)
                            },
                            valueRange = 10f..26f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Word Wrap")
                            Switch(
                                checked = wordWrap,
                                onCheckedChange = {
                                    wordWrap = it
                                    EditorSettings.setWordWrap(this@SettingsActivity, it)
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Line Numbers")
                            Switch(
                                checked = lineNumbers,
                                onCheckedChange = {
                                    lineNumbers = it
                                    EditorSettings.setLineNumbers(this@SettingsActivity, it)
                                }
                            )
                        }
                        Text(
                            "Love2D Engine v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
