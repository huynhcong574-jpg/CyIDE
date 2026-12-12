package dev.cyide.files

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.GravityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import dev.cyide.files.compress.ArchiveManager
import dev.cyide.files.ftpremote.RemoteFtpActivity
import dev.cyide.files.history.VisitHistoryActivity
import dev.cyide.files.module.activity.DetailsActivity
import dev.cyide.files.module.activity.OfficeViewerActivity
import dev.cyide.files.module.activity.RsAnalyzeActivity
import dev.cyide.files.module.activity.RsAudioPlayerActivity
import dev.cyide.files.module.activity.RsImageActivity
import dev.cyide.files.module.activity.RsWebShareActivity
import dev.cyide.files.module.activity.RsZipActivity
import dev.cyide.files.module.activity.SettingActivity
import dev.cyide.files.module.activity.ThemeActivity
import dev.cyide.files.module.markdown.MarkdownViewerActivity
import dev.cyide.files.ui.adapter.FileListAdapter
import dev.cyide.files.provider.ClipboardOperation
import dev.cyide.files.provider.ClipboardState
import dev.cyide.files.provider.FileItem
import dev.cyide.files.provider.HistoryManager
import dev.cyide.files.provider.LocalFileOperations
import dev.cyide.files.provider.PreferencesManager
import dev.cyide.files.provider.SortField
import dev.cyide.files.provider.SortOrder
import dev.cyide.files.provider.ThemeManager
import dev.cyide.files.provider.ViewMode
import dev.cyide.files.player.VideoPlayerActivity
import com.google.android.material.tabs.TabLayout
import dev.cyide.files.editor.TextEditorActivity
import dev.cyide.app.R
import dev.cyide.activities.main.MainActivity as IdeActivity
import dev.cyide.love2d.Love2dRunner
import dev.cyide.app.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class FileManagerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: FileListAdapter

    private val tabs = mutableListOf<File>()
    private var activeTabIndex = 0
    private var isSearchActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        if (ThemeManager.getTheme(this) == ThemeManager.THEME_BLACK) {
            setTheme(R.style.Theme_CyIDE_Black)
        }
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        setupRecycler()
        setupTabs()
        setupDrawer()
        setupActions()
        setupBackNavigation()

        val startDir = intent.getStringExtra(EXTRA_START_PATH)?.let { File(it) }
            ?: Environment.getExternalStorageDirectory()
        tabs.add(startDir)
        tabs.add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
        rebuildTabsUi()
        loadDirectory(startDir)
    }

    override fun onResume() {
        super.onResume()
        updatePermissionAndRefresh()
    }

    private fun setupRecycler() {
        adapter = FileListAdapter(
            onClick = { item -> handleItemClick(item) },
            onLongClick = { item -> handleItemLongClick(item) }
        )
        applyViewMode(PreferencesManager.getViewMode(this))
        binding.recyclerFiles.adapter = adapter
        binding.swipeRefresh.setOnRefreshListener {
            loadDirectory(currentDir())
        }
        binding.btnGrantPermission.setOnClickListener {
            requestStoragePermission()
        }
    }

    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (tab.position in tabs.indices && tab.position != activeTabIndex) {
                    activeTabIndex = tab.position
                    adapter.clearSelection()
                    updateSelectionUi()
                    loadDirectory(tabs[activeTabIndex])
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun rebuildTabsUi() {
        binding.tabLayout.removeAllTabs()
        tabs.forEachIndexed { index, dir ->
            val label = dir.name.ifEmpty { "Storage" }
            val tab = binding.tabLayout.newTab().setText(label)
            binding.tabLayout.addTab(tab, index == activeTabIndex)
        }
    }

    private fun setupDrawer() {
        binding.navigationView.setNavigationItemSelectedListener { item ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.nav_internal -> navigateTo(Environment.getExternalStorageDirectory())
                R.id.nav_downloads -> navigateTo(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
                R.id.nav_dcim -> navigateTo(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM))
                R.id.nav_music -> navigateTo(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC))
                R.id.nav_movies -> navigateTo(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES))
                R.id.nav_documents -> navigateTo(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS))
                R.id.nav_analyzer -> startActivity(Intent(this, RsAnalyzeActivity::class.java))
                R.id.nav_web_share -> startActivity(
                    Intent(this, RsWebShareActivity::class.java)
                        .putExtra(RsWebShareActivity.EXTRA_ROOT_PATH, currentDir().absolutePath)
                )
                R.id.nav_remote_ftp -> startActivity(Intent(this, RemoteFtpActivity::class.java))
                R.id.nav_history -> startActivity(Intent(this, VisitHistoryActivity::class.java))
                R.id.nav_theme -> startActivity(Intent(this, ThemeActivity::class.java))
                R.id.nav_settings -> startActivity(Intent(this, SettingActivity::class.java))
            }
            true
        }
    }

    private fun setupActions() {
        binding.btnCopy.setOnClickListener {
            val selected = adapter.getSelectedItems()
            if (selected.isNotEmpty()) {
                ClipboardState.set(ClipboardOperation.COPY, selected.map { it.path })
                adapter.clearSelection()
                updateSelectionUi()
                Toast.makeText(this, "${selected.size} item(s) copied", Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnCut.setOnClickListener {
            val selected = adapter.getSelectedItems()
            if (selected.isNotEmpty()) {
                ClipboardState.set(ClipboardOperation.CUT, selected.map { it.path })
                adapter.clearSelection()
                updateSelectionUi()
                Toast.makeText(this, "${selected.size} item(s) cut", Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnDelete.setOnClickListener {
            val selected = adapter.getSelectedItems()
            if (selected.isEmpty()) return@setOnClickListener
            if (PreferencesManager.confirmDelete(this)) {
                AlertDialog.Builder(this)
                    .setTitle("Delete ${selected.size} item(s)?")
                    .setMessage("This action cannot be undone.")
                    .setPositiveButton("Delete") { _, _ -> performDelete(selected) }
                    .setNegativeButton("Cancel", null)
                    .show()
            } else {
                performDelete(selected)
            }
        }
        binding.btnCompress.setOnClickListener {
            val selected = adapter.getSelectedItems()
            if (selected.isEmpty()) return@setOnClickListener
            promptCompress(selected)
        }
        binding.btnMore.setOnClickListener {
            val selected = adapter.getSelectedItems()
            if (selected.isEmpty()) return@setOnClickListener
            showMoreSelectionMenu(selected)
        }
        binding.fabPaste.setOnClickListener {
            performPaste()
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    binding.drawerLayout.isDrawerOpen(GravityCompat.START) ->
                        binding.drawerLayout.closeDrawer(GravityCompat.START)
                    adapter.isSelectionMode() -> {
                        adapter.clearSelection()
                        updateSelectionUi()
                    }
                    isSearchActive -> {
                        isSearchActive = false
                        loadDirectory(currentDir())
                    }
                    else -> {
                        val parent = currentDir().parentFile
                        val root = Environment.getExternalStorageDirectory()
                        if (parent != null && currentDir().absolutePath != root.absolutePath &&
                            currentDir().absolutePath.startsWith(root.absolutePath)
                        ) {
                            navigateTo(parent)
                        } else {
                            finish()
                        }
                    }
                }
            }
        })
    }

    private fun currentDir(): File = tabs.getOrElse(activeTabIndex) { Environment.getExternalStorageDirectory() }

    private fun navigateTo(dir: File) {
        if (!dir.exists() || !dir.isDirectory) {
            Toast.makeText(this, "Directory unavailable: ${dir.absolutePath}", Toast.LENGTH_SHORT).show()
            return
        }
        isSearchActive = false
        tabs[activeTabIndex] = dir
        binding.tabLayout.getTabAt(activeTabIndex)?.text = dir.name.ifEmpty { "Storage" }
        adapter.clearSelection()
        updateSelectionUi()
        loadDirectory(dir)
    }

    private fun updatePermissionAndRefresh() {
        val hasPerm = hasStoragePermission()
        binding.btnGrantPermission.visibility = if (hasPerm) View.GONE else View.VISIBLE
        if (hasPerm) {
            loadDirectory(currentDir())
        } else {
            binding.emptyView.visibility = View.VISIBLE
            binding.tvEmptyTitle.text = getString(R.string.permission_storage_msg)
        }
        updatePasteFab()
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE),
                1001
            )
        }
    }

    private fun loadDirectory(dir: File) {
        binding.swipeRefresh.isRefreshing = true
        updateBreadcrumbs(dir)
        updateStorageBar(dir)
        HistoryManager.recordVisit(this, dir.absolutePath)

        lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                LocalFileOperations.listDirectory(
                    dir,
                    PreferencesManager.showHidden(this@FileManagerActivity),
                    PreferencesManager.getSortField(this@FileManagerActivity),
                    PreferencesManager.getSortOrder(this@FileManagerActivity)
                )
            }
            binding.swipeRefresh.isRefreshing = false
            adapter.submitList(items)
            binding.emptyView.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            if (items.isEmpty() && hasStoragePermission()) {
                binding.tvEmptyTitle.text = "Empty folder"
                binding.btnGrantPermission.visibility = View.GONE
            }
            updatePasteFab()
        }
    }

    private fun updateBreadcrumbs(dir: File) {
        binding.pathContainer.removeAllViews()
        val parts = mutableListOf<File>()
        var cursor: File? = dir
        val root = Environment.getExternalStorageDirectory()
        while (cursor != null) {
            parts.add(0, cursor)
            if (cursor.absolutePath == root.absolutePath) break
            cursor = cursor.parentFile
        }
        parts.forEachIndexed { idx, file ->
            val tv = TextView(this).apply {
                text = if (file.absolutePath == root.absolutePath) "Internal" else file.name
                textSize = 13f
                setPadding(16, 8, 16, 8)
                setOnClickListener { navigateTo(file) }
            }
            binding.pathContainer.addView(tv)
            if (idx < parts.lastIndex) {
                val sep = TextView(this).apply {
                    text = "›"
                    textSize = 14f
                    setPadding(4, 8, 4, 8)
                }
                binding.pathContainer.addView(sep)
            }
        }
        binding.pathScrollView.post { binding.pathScrollView.fullScroll(View.FOCUS_RIGHT) }
    }

    private fun updateStorageBar(dir: File) {
        val (used, total) = LocalFileOperations.getStorageStats(dir)
        if (total > 0) {
            val pct = ((used.toDouble() / total.toDouble()) * 100).toInt().coerceIn(0, 100)
            binding.progressStorage.progress = pct
            binding.tvStorageSummary.text =
                "${LocalFileOperations.formatSize(used)} used of ${LocalFileOperations.formatSize(total)} ($pct%)"
        }
    }

    private fun handleItemClick(item: FileItem) {
        if (adapter.isSelectionMode()) {
            adapter.toggleSelection(item.path)
            updateSelectionUi()
            return
        }
        if (item.isDirectory) {
            navigateTo(File(item.path))
        } else {
            openFile(item)
        }
    }

    private fun handleItemLongClick(item: FileItem) {
        adapter.toggleSelection(item.path)
        updateSelectionUi()
    }

    private fun updateSelectionUi() {
        val count = adapter.getSelectedItems().size
        binding.selectionActionBar.visibility = if (count > 0) View.VISIBLE else View.GONE
        binding.toolbar.title = if (count > 0) "$count selected" else getString(R.string.files_title)
        updatePasteFab()
    }

    private fun updatePasteFab() {
        binding.fabPaste.visibility =
            if (ClipboardState.hasItems() && !adapter.isSelectionMode()) View.VISIBLE else View.GONE
    }

    private fun openFile(item: FileItem) {
        val ext = item.name.substringAfterLast('.', "").lowercase(Locale.getDefault())
        when {
            ext == "love" -> {
                Love2dRunner.runLoveFile(this, File(item.path))
            }
            ext == "lua" -> {
                startActivity(
                    Intent(this, IdeActivity::class.java)
                        .putExtra(IdeActivity.EXTRA_OPEN_FILE, item.path)
                )
            }
            ext in setOf("zip", "jar", "apk", "apks", "xapk", "tar", "gz", "tgz", "xz", "bz2", "7z") -> {
                startActivity(
                    Intent(this, RsZipActivity::class.java)
                        .putExtra(RsZipActivity.EXTRA_ARCHIVE_PATH, item.path)
                )
            }
            item.mimeType.startsWith("image/") -> {
                startActivity(
                    Intent(this, RsImageActivity::class.java)
                        .putExtra(RsImageActivity.EXTRA_IMAGE_PATH, item.path)
                )
            }
            item.mimeType.startsWith("audio/") -> {
                startActivity(
                    Intent(this, RsAudioPlayerActivity::class.java)
                        .putExtra(RsAudioPlayerActivity.EXTRA_AUDIO_PATH, item.path)
                )
            }
            item.mimeType.startsWith("video/") -> {
                startActivity(
                    Intent(this, VideoPlayerActivity::class.java)
                        .putExtra(VideoPlayerActivity.EXTRA_VIDEO_PATH, item.path)
                )
            }
            ext == "pdf" -> {
                startActivity(
                    Intent(this, OfficeViewerActivity::class.java)
                        .putExtra(OfficeViewerActivity.EXTRA_FILE_PATH, item.path)
                )
            }
            ext in setOf("md", "markdown") -> {
                startActivity(
                    Intent(this, MarkdownViewerActivity::class.java)
                        .putExtra(MarkdownViewerActivity.EXTRA_FILE_PATH, item.path)
                )
            }
            ext in setOf(
                "txt", "json", "xml", "js", "html", "htm", "css", "kt", "java",
                "py", "sh", "gradle", "kts", "yml", "yaml", "log", "ini", "conf",
                "properties", "c", "cpp", "h", "hpp", "csv"
            ) || item.mimeType.startsWith("text/") -> {
                startActivity(
                    Intent(this, TextEditorActivity::class.java)
                        .putExtra(TextEditorActivity.EXTRA_FILE_PATH, item.path)
                )
            }
            else -> {
                val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", File(item.path))
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, item.mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { startActivity(Intent.createChooser(intent, "Open with")) }
                    .onFailure { Toast.makeText(this, "No app found to open ${item.name}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun performDelete(selected: List<FileItem>) {
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                selected.all { File(it.path).deleteRecursively() }
            }
            adapter.clearSelection()
            updateSelectionUi()
            loadDirectory(currentDir())
            Toast.makeText(
                this@FileManagerActivity,
                if (ok) "Deleted" else "Some items could not be deleted",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun performPaste() {
        val op = ClipboardState.operation ?: return
        val sources = ClipboardState.paths.map { File(it) }
        val dest = currentDir()
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                sources.all { src ->
                    if (op == ClipboardOperation.COPY) LocalFileOperations.copyRecursively(src, dest)
                    else LocalFileOperations.moveRecursively(src, dest)
                }
            }
            if (op == ClipboardOperation.CUT) ClipboardState.clear()
            loadDirectory(dest)
            Toast.makeText(
                this@FileManagerActivity,
                if (ok) "Operation complete" else "Some items failed",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun promptCompress(selected: List<FileItem>) {
        val input = EditText(this).apply {
            setText(if (selected.size == 1) "${selected.first().name}.zip" else "archive.zip")
        }
        AlertDialog.Builder(this)
            .setTitle("Create ZIP Archive")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val outName = input.text.toString().trim().ifEmpty { "archive.zip" }
                val outFile = File(currentDir(), outName)
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        ArchiveManager.createZip(selected.map { File(it.path) }, outFile)
                    }
                    adapter.clearSelection()
                    updateSelectionUi()
                    loadDirectory(currentDir())
                    Toast.makeText(
                        this@FileManagerActivity,
                        if (ok) "Created ${outFile.name}" else "Compression failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showMoreSelectionMenu(selected: List<FileItem>) {
        val options = mutableListOf("Properties & Checksums")
        if (selected.size == 1) options.add(0, "Rename")
        AlertDialog.Builder(this)
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    "Rename" -> promptRename(selected.first())
                    "Properties & Checksums" -> {
                        startActivity(
                            Intent(this, DetailsActivity::class.java)
                                .putExtra(DetailsActivity.EXTRA_FILE_PATH, selected.first().path)
                        )
                    }
                }
            }
            .show()
    }

    private fun promptRename(item: FileItem) {
        val input = EditText(this).apply { setText(item.name) }
        AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    val src = File(item.path)
                    val dst = File(src.parentFile, newName)
                    if (src.renameTo(dst)) {
                        adapter.clearSelection()
                        updateSelectionUi()
                        loadDirectory(currentDir())
                    } else {
                        Toast.makeText(this, "Rename failed", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_search -> { promptSearch(); true }
            R.id.action_new_folder -> { promptCreate(isDir = true); true }
            R.id.action_new_file -> { promptCreate(isDir = false); true }
            R.id.action_sort -> { promptSort(); true }
            R.id.action_view_mode -> { toggleViewMode(); true }
            R.id.action_select_all -> { adapter.selectAll(); updateSelectionUi(); true }
            R.id.action_settings -> { startActivity(Intent(this, SettingActivity::class.java)); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun promptSearch() {
        val input = EditText(this).apply { hint = "Search in ${currentDir().name}..." }
        AlertDialog.Builder(this)
            .setTitle("Search Files")
            .setView(input)
            .setPositiveButton("Search") { _, _ ->
                val q = input.text.toString().trim()
                if (q.isNotEmpty()) {
                    isSearchActive = true
                    binding.swipeRefresh.isRefreshing = true
                    lifecycleScope.launch {
                        val results = withContext(Dispatchers.IO) {
                            LocalFileOperations.searchFiles(
                                currentDir(),
                                q,
                                PreferencesManager.showHidden(this@FileManagerActivity)
                            )
                        }
                        binding.swipeRefresh.isRefreshing = false
                        adapter.submitList(results)
                        binding.emptyView.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun promptCreate(isDir: Boolean) {
        val input = EditText(this).apply { hint = if (isDir) "Folder name" else "File name" }
        AlertDialog.Builder(this)
            .setTitle(if (isDir) "New Folder" else "New File")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    val target = File(currentDir(), name)
                    val ok = runCatching { if (isDir) target.mkdirs() else target.createNewFile() }.getOrDefault(false)
                    if (ok) loadDirectory(currentDir())
                    else Toast.makeText(this, "Creation failed", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun promptSort() {
        val options = arrayOf("Name (A-Z)", "Name (Z-A)", "Size (Smallest)", "Size (Largest)", "Date (Newest)", "Type")
        AlertDialog.Builder(this)
            .setTitle("Sort By")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> { PreferencesManager.setSortField(this, SortField.NAME); PreferencesManager.setSortOrder(this, SortOrder.ASC) }
                    1 -> { PreferencesManager.setSortField(this, SortField.NAME); PreferencesManager.setSortOrder(this, SortOrder.DESC) }
                    2 -> { PreferencesManager.setSortField(this, SortField.SIZE); PreferencesManager.setSortOrder(this, SortOrder.ASC) }
                    3 -> { PreferencesManager.setSortField(this, SortField.SIZE); PreferencesManager.setSortOrder(this, SortOrder.DESC) }
                    4 -> { PreferencesManager.setSortField(this, SortField.DATE); PreferencesManager.setSortOrder(this, SortOrder.DESC) }
                    5 -> { PreferencesManager.setSortField(this, SortField.TYPE); PreferencesManager.setSortOrder(this, SortOrder.ASC) }
                }
                loadDirectory(currentDir())
            }
            .show()
    }

    private fun toggleViewMode() {
        val next = if (PreferencesManager.getViewMode(this) == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
        PreferencesManager.setViewMode(this, next)
        applyViewMode(next)
    }

    private fun applyViewMode(mode: ViewMode) {
        binding.recyclerFiles.layoutManager =
            if (mode == ViewMode.GRID) GridLayoutManager(this, 3) else LinearLayoutManager(this)
        adapter.viewMode = mode
    }

    companion object {
        const val EXTRA_START_PATH = "extra_start_path"
    }
}
