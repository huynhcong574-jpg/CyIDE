package dev.cyide.activities.main

import dev.cyide.files.FileManagerActivity
import dev.cyide.ui.CyHeader
import dev.cyide.ui.CyIdeTheme
import dev.cyide.ui.LowPolyBackground
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.cyide.activities.settings.EditorSettings
import dev.cyide.activities.settings.SettingsActivity
import dev.cyide.love2d.Love2dRunner
import dev.cyide.love2d.apk.LoveApkExporter
import dev.cyide.love2d.logs.LoveLogsBottomSheet
import dev.cyide.love2d.logs.LoveLogsState
import dev.cyide.love2d.template.LoveProjectTemplate
import dev.cyide.project.ProjectCreatorActivity
import dev.cyide.utils.ApplicationContext
import dev.cyide.utils.showToast
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.launch
import java.io.File

data class OpenEditorTab(
    val file: File,
    var content: String,
    var dirty: Boolean = false
)

class MainActivity : ComponentActivity() {
    companion object {
        /** Absolute path of a file (e.g. a .lua picked in the file manager) to open in the editor. */
        const val EXTRA_OPEN_FILE = "dev.cyide.extra.OPEN_FILE"
    }

    private var activeProjectState = mutableStateOf<File?>(null)
    private val openTabs = mutableStateListOf<OpenEditorTab>()
    private var activeTabIndex = mutableStateOf(-1)

    private val createProjectLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val created = result.data?.getStringExtra(ProjectCreatorActivity.EXTRA_CREATED_PATH)
        if (result.resultCode == RESULT_OK && created != null) {
            openProject(File(created))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ensureDefaultProject()
        handleIncomingIntent(intent)

        setContent {
            CyIdeTheme {
                IdeWorkspace()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun ensureDefaultProject() {
        val projects = ApplicationContext.projectsDir.listFiles()?.filter { it.isDirectory }.orEmpty()
        if (projects.isEmpty()) {
            val starter = File(ApplicationContext.projectsDir, "HelloLove")
            LoveProjectTemplate.ALL[1].createProject(this, starter)
            openProject(starter)
        } else if (activeProjectState.value == null) {
            openProject(projects.first())
        }
    }

    private fun openProject(projectDir: File) {
        activeProjectState.value = projectDir
        openTabs.clear()
        val mainLua = File(projectDir, "main.lua")
        if (mainLua.isFile) {
            openFile(mainLua)
        }
    }

    private fun openFile(file: File) {
        val existing = openTabs.indexOfFirst { it.file.absolutePath == file.absolutePath }
        if (existing >= 0) {
            activeTabIndex.value = existing
            return
        }
        val text = runCatching { file.readText() }.getOrDefault("")
        openTabs.add(OpenEditorTab(file, text))
        activeTabIndex.value = openTabs.lastIndex
    }

    private fun saveActiveTab() {
        val idx = activeTabIndex.value
        val tab = openTabs.getOrNull(idx) ?: return
        runCatching {
            tab.file.writeText(tab.content)
            tab.dirty = false
            showToast("Saved ${tab.file.name}")
        }.onFailure {
            showToast("Save failed: ${it.message}")
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent?.getStringExtra(EXTRA_OPEN_FILE)?.let { path ->
            val f = File(path)
            if (f.isFile) {
                activeProjectState.value = f.parentFile
                openFile(f)
            }
            intent.removeExtra(EXTRA_OPEN_FILE)
        }
        val data: Uri = intent?.data ?: return
        if (data.scheme == "cyide") {
            showToast("Auth callback received")
            return
        }
        if (data.path?.endsWith(".love", ignoreCase = true) == true && data.scheme == "file") {
            data.path?.let { Love2dRunner.runLoveFile(this, File(it)) }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun IdeWorkspace() {
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val projectDir = activeProjectState.value
        var showExportDialog by remember { mutableStateOf(false) }
        var showLogs by remember { mutableStateOf(false) }
        var editorRef by remember { mutableStateOf<CodeEditor?>(null) }

        val projectFiles = remember(projectDir) {
            projectDir?.let { dir ->
                dir.walkTopDown()
                    .filter { it.isFile && !it.name.startsWith(".") }
                    .sortedBy { it.relativeTo(dir).path }
                    .toList()
            }.orEmpty()
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                    CyHeader(title = "CyIDE", subtitle = "LÖVE 2D · Lua · Files")
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = projectDir?.name ?: "No Project",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                startActivity(Intent(this@MainActivity, FileManagerActivity::class.java)
                                    .putExtra(FileManagerActivity.EXTRA_START_PATH, projectDir?.parentFile?.absolutePath))
                            }) {
                                Icon(Icons.Default.Folder, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Files")
                            }
                            OutlinedButton(onClick = {
                                createProjectLauncher.launch(
                                    Intent(this@MainActivity, ProjectCreatorActivity::class.java)
                                )
                            }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("New")
                            }
                            OutlinedButton(onClick = { showExportDialog = true }) {
                                Text("Export")
                            }
                        }
                    }
                    HorizontalDivider()
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(projectFiles) { file ->
                            val rel = projectDir?.let { file.relativeTo(it).path } ?: file.name
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        openFile(file)
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(rel, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(projectDir?.name ?: "CyIDE") },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Files")
                            }
                        },
                        actions = {
                            IconButton(onClick = {
                                editorRef?.let { ed ->
                                    openTabs.getOrNull(activeTabIndex.value)?.content = ed.text.toString()
                                }
                                saveActiveTab()
                            }) {
                                Icon(Icons.Default.Save, contentDescription = "Save")
                            }
                            IconButton(onClick = { showLogs = true }) {
                                Icon(Icons.Default.Terminal, contentDescription = "Logs")
                            }
                            IconButton(onClick = {
                                editorRef?.let { ed ->
                                    openTabs.getOrNull(activeTabIndex.value)?.content = ed.text.toString()
                                }
                                saveActiveTab()
                                projectDir?.let { Love2dRunner.runProject(this@MainActivity, it) }
                            }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Run")
                            }
                            IconButton(onClick = {
                                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                            }) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                        }
                    )
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    if (openTabs.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(openTabs.size) { index ->
                                val tab = openTabs[index]
                                FilterChip(
                                    selected = index == activeTabIndex.value,
                                    onClick = {
                                        editorRef?.let { ed ->
                                            openTabs.getOrNull(activeTabIndex.value)?.content = ed.text.toString()
                                        }
                                        activeTabIndex.value = index
                                    },
                                    label = { Text(tab.file.name) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Close",
                                            modifier = Modifier.clickable {
                                                openTabs.removeAt(index)
                                                if (activeTabIndex.value >= openTabs.size) {
                                                    activeTabIndex.value = openTabs.lastIndex
                                                }
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    val currentTab = openTabs.getOrNull(activeTabIndex.value)
                    if (currentTab == null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            LowPolyBackground(Modifier.fillMaxSize(), seed = 21L, alpha = 0.22f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Open a file from the drawer or create a new project")
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = {
                                    createProjectLauncher.launch(
                                        Intent(this@MainActivity, ProjectCreatorActivity::class.java)
                                    )
                                }) {
                                    Text("New LÖVE Project")
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = {
                                    startActivity(Intent(this@MainActivity, FileManagerActivity::class.java))
                                }) {
                                    Text("Open File Manager")
                                }
                            }
                        }
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                CodeEditor(ctx).apply {
                                    setTextSize(EditorSettings.getFontSize(ctx))
                                    isWordwrap = EditorSettings.isWordWrap(ctx)
                                    isLineNumberEnabled = EditorSettings.showLineNumbers(ctx)
                                    typefaceText = android.graphics.Typeface.MONOSPACE
                                    editorRef = this
                                }
                            },
                            update = { editor ->
                                if (editor.text.toString() != currentTab.content) {
                                    editor.setText(currentTab.content)
                                }
                                editor.setTextSize(EditorSettings.getFontSize(editor.context))
                                editor.isWordwrap = EditorSettings.isWordWrap(editor.context)
                                editor.isLineNumberEnabled = EditorSettings.showLineNumbers(editor.context)
                            }
                        )
                    }
                }
            }
        }

        if (showLogs && projectDir != null) {
            val cacheLove = File(cacheDir, "${projectDir.name}.love").absolutePath
            LoveLogsBottomSheet(
                gamePath = cacheLove,
                onDismiss = { showLogs = false }
            )
        }

        if (showExportDialog && projectDir != null) {
            AlertDialog(
                onDismissRequest = { showExportDialog = false },
                title = { Text("Export ${projectDir.name}") },
                text = { Text("Export as a .love package or standalone Android APK.") },
                confirmButton = {
                    Button(onClick = {
                        showExportDialog = false
                        scope.launch {
                            val outApk = File(getExternalFilesDir(null) ?: filesDir, "${projectDir.name}.apk")
                            val cfg = LoveApkExporter.defaultConfigFor(projectDir)
                            LoveApkExporter.exportUnsignedOrDebugApk(this@MainActivity, projectDir, cfg, outApk)
                            showToast("Exported APK: ${outApk.absolutePath}")
                        }
                    }) {
                        Text("Export APK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showExportDialog = false
                        scope.launch {
                            val outLove = File(getExternalFilesDir(null) ?: filesDir, "${projectDir.name}.love")
                            LoveApkExporter.exportLoveArchive(projectDir, outLove)
                            showToast("Exported .love: ${outLove.absolutePath}")
                        }
                    }) {
                        Text("Export .love")
                    }
                }
            )
        }
    }
}
