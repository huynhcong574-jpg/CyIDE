package dev.cyide.love2d.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap

enum class LogType {
    DEBUG, INFO, WARN, ERROR
}

data class LogLine(
    val timestamp: String,
    val tag: String,
    val message: String,
    val type: LogType = LogType.INFO
)

object LoveLogsState {
    var isVisible by mutableStateOf(false)
    val pidMap = ConcurrentHashMap<String, Int>()
    val logsByGame = ConcurrentHashMap<String, SnapshotStateList<LogLine>>()

    fun logsFor(gamePath: String): SnapshotStateList<LogLine> =
        logsByGame.getOrPut(gamePath) { mutableStateListOf() }

    fun append(gamePath: String, rawLines: List<String>) {
        val list = logsFor(gamePath)
        for (raw in rawLines) {
            val type = when {
                raw.contains("Error:", ignoreCase = true) || raw.contains("[ERROR]", ignoreCase = true) -> LogType.ERROR
                raw.contains("[WARN]", ignoreCase = true) -> LogType.WARN
                raw.contains("[DEBUG]", ignoreCase = true) -> LogType.DEBUG
                else -> LogType.INFO
            }
            list.add(LogLine(timestamp = "", tag = "LOVE", message = raw, type = type))
        }
        while (list.size > 1000) {
            list.removeAt(0)
        }
    }

    fun clear(gamePath: String) {
        logsByGame[gamePath]?.clear()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoveLogsBottomSheet(
    gamePath: String,
    onDismiss: () -> Unit
) {
    val logs = LoveLogsState.logsFor(gamePath)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 480.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LÖVE Runtime Logs", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { LoveLogsState.clear(gamePath) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Clear logs")
                }
            }
            if (logs.isEmpty()) {
                Text(
                    "No runtime logs captured yet. Run a LÖVE project to stream logs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(logs) { line ->
                        val color = when (line.type) {
                            LogType.ERROR -> MaterialTheme.colorScheme.error
                            LogType.WARN -> Color(0xFFFFA000)
                            LogType.DEBUG -> MaterialTheme.colorScheme.onSurfaceVariant
                            LogType.INFO -> MaterialTheme.colorScheme.onSurface
                        }
                        Text(
                            text = line.message,
                            color = color,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
