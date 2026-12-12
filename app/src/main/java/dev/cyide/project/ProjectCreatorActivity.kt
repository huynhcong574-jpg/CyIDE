package dev.cyide.project

import dev.cyide.ui.CyIdeTheme
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.cyide.love2d.template.LoveProjectTemplate
import dev.cyide.utils.ApplicationContext
import dev.cyide.utils.showToast
import java.io.File

class ProjectCreatorActivity : ComponentActivity() {
    companion object {
        const val EXTRA_CREATED_PATH = "created_project_path"
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CyIdeTheme {
                var projectName by remember { mutableStateOf("MyLoveGame") }
                var selected by remember { mutableStateOf(LoveProjectTemplate.ALL.first()) }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("New LÖVE Project") },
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = projectName,
                            onValueChange = { projectName = it },
                            label = { Text("Project Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Select Template", style = MaterialTheme.typography.titleSmall)
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(LoveProjectTemplate.ALL) { template ->
                                val isSelected = template.id == selected.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selected = template },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(template.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            template.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(onClick = {
                                val sanitized = projectName.trim().ifEmpty { "MyLoveGame" }
                                val targetDir = File(ApplicationContext.projectsDir, sanitized)
                                if (targetDir.exists()) {
                                    showToast("Project '$sanitized' already exists")
                                    return@Button
                                }
                                selected.createProject(this@ProjectCreatorActivity, targetDir)
                                setResult(RESULT_OK, Intent().putExtra(EXTRA_CREATED_PATH, targetDir.absolutePath))
                                finish()
                            }) {
                                Text("Create Project")
                            }
                        }
                    }
                }
            }
        }
    }
}
