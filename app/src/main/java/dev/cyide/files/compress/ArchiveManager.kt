package dev.cyide.files.compress

import org.apache.commons.compress.archivers.ArchiveEntry
import org.apache.commons.compress.archivers.ArchiveInputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

data class ArchiveItem(
    val name: String,
    val size: Long,
    val isDirectory: Boolean
)

object ArchiveManager {

    fun listEntries(archiveFile: File): List<ArchiveItem> {
        val lower = archiveFile.name.lowercase(Locale.getDefault())
        return when {
            lower.endsWith(".7z") -> listSevenZ(archiveFile)
            lower.endsWith(".zip") || lower.endsWith(".jar") || lower.endsWith(".apk") ||
                lower.endsWith(".apks") || lower.endsWith(".xapk") -> listZip(archiveFile)
            lower.endsWith(".tar") || lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ||
                lower.endsWith(".tar.xz") || lower.endsWith(".tar.bz2") -> listTar(archiveFile, lower)
            else -> emptyList()
        }
    }

    fun extractAll(archiveFile: File, destDir: File): Boolean {
        if (!destDir.exists()) destDir.mkdirs()
        val lower = archiveFile.name.lowercase(Locale.getDefault())
        return runCatching {
            when {
                lower.endsWith(".7z") -> extractSevenZ(archiveFile, destDir)
                lower.endsWith(".zip") || lower.endsWith(".jar") || lower.endsWith(".apk") ||
                    lower.endsWith(".apks") || lower.endsWith(".xapk") -> extractZip(archiveFile, destDir)
                lower.endsWith(".tar") || lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ||
                    lower.endsWith(".tar.xz") || lower.endsWith(".tar.bz2") -> extractTar(archiveFile, lower, destDir)
                else -> return false
            }
            true
        }.getOrDefault(false)
    }

    fun createZip(sources: List<File>, outputZip: File): Boolean {
        return runCatching {
            ZipArchiveOutputStream(FileOutputStream(outputZip)).use { zos ->
                for (src in sources) {
                    addFileToZip(zos, src, "")
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun addFileToZip(zos: ZipArchiveOutputStream, file: File, parentPath: String) {
        val entryName = if (parentPath.isEmpty()) file.name else "$parentPath/${file.name}"
        if (file.isDirectory) {
            val dirEntry = ZipArchiveEntry("$entryName/")
            zos.putArchiveEntry(dirEntry)
            zos.closeArchiveEntry()
            file.listFiles()?.forEach { child -> addFileToZip(zos, child, entryName) }
        } else {
            val entry = ZipArchiveEntry(file, entryName)
            zos.putArchiveEntry(entry)
            FileInputStream(file).use { it.copyTo(zos) }
            zos.closeArchiveEntry()
        }
    }

    private fun listZip(file: File): List<ArchiveItem> {
        val list = mutableListOf<ArchiveItem>()
        ZipFile.builder().setFile(file).get().use { zip ->
            val entries = zip.entries
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                list.add(ArchiveItem(e.name, e.size.coerceAtLeast(0L), e.isDirectory))
            }
        }
        return list
    }

    private fun extractZip(file: File, destDir: File) {
        ZipFile.builder().setFile(file).get().use { zip ->
            val entries = zip.entries
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                val out = safeResolve(destDir, e.name) ?: continue
                if (e.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    zip.getInputStream(e).use { input ->
                        FileOutputStream(out).use { output -> input.copyTo(output) }
                    }
                }
            }
        }
    }

    private fun listSevenZ(file: File): List<ArchiveItem> {
        val list = mutableListOf<ArchiveItem>()
        SevenZFile.builder().setFile(file).get().use { sz ->
            var entry = sz.nextEntry
            while (entry != null) {
                list.add(ArchiveItem(entry.name, entry.size.coerceAtLeast(0L), entry.isDirectory))
                entry = sz.nextEntry
            }
        }
        return list
    }

    private fun extractSevenZ(file: File, destDir: File) {
        SevenZFile.builder().setFile(file).get().use { sz ->
            var entry = sz.nextEntry
            val buffer = ByteArray(64 * 1024)
            while (entry != null) {
                val out = safeResolve(destDir, entry.name)
                if (out != null) {
                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        FileOutputStream(out).use { fos ->
                            var read = sz.read(buffer)
                            while (read > 0) {
                                fos.write(buffer, 0, read)
                                read = sz.read(buffer)
                            }
                        }
                    }
                }
                entry = sz.nextEntry
            }
        }
    }

    private fun openTarStream(file: File, lower: String): ArchiveInputStream<*> {
        val raw = BufferedInputStream(FileInputStream(file))
        val decompressed = when {
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> GzipCompressorInputStream(raw)
            lower.endsWith(".tar.xz") -> XZCompressorInputStream(raw)
            lower.endsWith(".tar.bz2") -> BZip2CompressorInputStream(raw)
            else -> raw
        }
        return TarArchiveInputStream(decompressed)
    }

    private fun listTar(file: File, lower: String): List<ArchiveItem> {
        val list = mutableListOf<ArchiveItem>()
        openTarStream(file, lower).use { tar ->
            var entry: ArchiveEntry? = tar.nextEntry
            while (entry != null) {
                list.add(ArchiveItem(entry.name, entry.size.coerceAtLeast(0L), entry.isDirectory))
                entry = tar.nextEntry
            }
        }
        return list
    }

    private fun extractTar(file: File, lower: String, destDir: File) {
        openTarStream(file, lower).use { tar ->
            var entry: ArchiveEntry? = tar.nextEntry
            while (entry != null) {
                val out = safeResolve(destDir, entry.name)
                if (out != null) {
                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        FileOutputStream(out).use { fos -> tar.copyTo(fos) }
                    }
                }
                entry = tar.nextEntry
            }
        }
    }

    private fun safeResolve(destDir: File, entryName: String): File? {
        val out = File(destDir, entryName)
        val canonicalDest = destDir.canonicalPath
        val canonicalOut = out.canonicalPath
        return if (canonicalOut.startsWith(canonicalDest + File.separator) || canonicalOut == canonicalDest) out else null
    }
}
