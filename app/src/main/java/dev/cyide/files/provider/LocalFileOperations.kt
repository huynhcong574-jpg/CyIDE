package dev.cyide.files.provider

import android.os.StatFs
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LocalFileOperations {

    fun listDirectory(
        dir: File,
        showHidden: Boolean,
        sortField: SortField,
        sortOrder: SortOrder
    ): List<FileItem> {
        val children = dir.listFiles() ?: return emptyList()
        val filtered = if (showHidden) children.toList() else children.filter { !it.isHidden && !it.name.startsWith(".") }
        val mapped = filtered.map { file ->
            val isDir = file.isDirectory
            val count = if (isDir) (file.list()?.size ?: 0) else 0
            FileItem(
                name = file.name,
                path = file.absolutePath,
                isDirectory = isDir,
                size = if (isDir) 0L else file.length(),
                lastModified = file.lastModified(),
                childCount = count,
                isHidden = file.isHidden || file.name.startsWith("."),
                mimeType = if (isDir) "inode/directory" else guessMimeType(file.name)
            )
        }
        val comparator = Comparator<FileItem> { a, b ->
            if (a.isDirectory != b.isDirectory) {
                return@Comparator if (a.isDirectory) -1 else 1
            }
            val cmp = when (sortField) {
                SortField.NAME -> a.name.lowercase(Locale.getDefault()).compareTo(b.name.lowercase(Locale.getDefault()))
                SortField.SIZE -> a.size.compareTo(b.size)
                SortField.DATE -> a.lastModified.compareTo(b.lastModified)
                SortField.TYPE -> a.name.substringAfterLast('.', "").lowercase(Locale.getDefault())
                    .compareTo(b.name.substringAfterLast('.', "").lowercase(Locale.getDefault()))
            }
            if (sortOrder == SortOrder.ASC) cmp else -cmp
        }
        return mapped.sortedWith(comparator)
    }

    fun searchFiles(root: File, query: String, showHidden: Boolean, maxResults: Int = 500): List<FileItem> {
        if (query.isBlank()) return emptyList()
        val lower = query.lowercase(Locale.getDefault())
        val results = mutableListOf<FileItem>()
        val queue = ArrayDeque<File>()
        queue.add(root)
        while (queue.isNotEmpty() && results.size < maxResults) {
            val current = queue.removeFirst()
            val files = current.listFiles() ?: continue
            for (f in files) {
                if (!showHidden && (f.isHidden || f.name.startsWith("."))) continue
                if (f.name.lowercase(Locale.getDefault()).contains(lower)) {
                    results.add(
                        FileItem(
                            name = f.name,
                            path = f.absolutePath,
                            isDirectory = f.isDirectory,
                            size = if (f.isDirectory) 0L else f.length(),
                            lastModified = f.lastModified(),
                            childCount = if (f.isDirectory) (f.list()?.size ?: 0) else 0,
                            mimeType = if (f.isDirectory) "inode/directory" else guessMimeType(f.name)
                        )
                    )
                    if (results.size >= maxResults) break
                }
                if (f.isDirectory) queue.addLast(f)
            }
        }
        return results
    }

    fun copyRecursively(src: File, destDir: File): Boolean {
        if (!src.exists()) return false
        val target = uniqueTarget(destDir, src.name)
        return if (src.isDirectory) {
            if (!target.exists() && !target.mkdirs()) return false
            val children = src.listFiles() ?: return true
            children.all { copyRecursively(it, target) }
        } else {
            runCatching {
                FileInputStream(src).use { input ->
                    FileOutputStream(target).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
                true
            }.getOrDefault(false)
        }
    }

    fun moveRecursively(src: File, destDir: File): Boolean {
        val target = uniqueTarget(destDir, src.name)
        if (src.renameTo(target)) return true
        return if (copyRecursively(src, destDir)) {
            src.deleteRecursively()
        } else {
            false
        }
    }

    fun uniqueTarget(destDir: File, name: String): File {
        var candidate = File(destDir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.', name)
        val ext = if ('.' in name) "." + name.substringAfterLast('.') else ""
        var idx = 1
        while (candidate.exists()) {
            candidate = File(destDir, "$base ($idx)$ext")
            idx++
        }
        return candidate
    }

    fun guessMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.getDefault())
        if (ext.isEmpty()) return "application/octet-stream"
        return when (ext) {
            "md", "markdown" -> "text/markdown"
            "7z" -> "application/x-7z-compressed"
            "rar" -> "application/x-rar-compressed"
            "tar" -> "application/x-tar"
            "gz", "tgz" -> "application/gzip"
            "xz" -> "application/x-xz"
            "bz2" -> "application/x-bzip2"
            "apk", "apks", "xapk" -> "application/vnd.android.package-archive"
            "mobi", "azw3", "epub" -> "application/epub+zip"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        return DecimalFormat("#,##0.##").format(bytes / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
    }

    fun formatDate(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

    fun getStorageStats(path: File): Pair<Long, Long> {
        return runCatching {
            val stat = StatFs(path.absolutePath)
            val total = stat.totalBytes
            val free = stat.availableBytes
            (total - free) to total
        }.getOrDefault(0L to 0L)
    }
}
