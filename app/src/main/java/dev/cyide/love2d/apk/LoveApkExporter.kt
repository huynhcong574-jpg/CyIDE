package dev.cyide.love2d.apk

import android.content.Context
import com.android.apksig.ApkSigner
import dev.cyide.love2d.Love2dRunner
import dev.cyide.love2d.ProjectConf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class LoveExportConfig(
    val appName: String,
    val packageName: String,
    val versionName: String = "1.0.0",
    val versionCode: Int = 1,
    val abis: List<String> = listOf("arm64-v8a")
)

object LoveApkExporter {
    suspend fun exportLoveArchive(projectDir: File, outputFile: File): File = withContext(Dispatchers.IO) {
        Love2dRunner.zipDirectory(projectDir, outputFile)
        outputFile
    }

    suspend fun exportUnsignedOrDebugApk(
        context: Context,
        projectDir: File,
        config: LoveExportConfig,
        outputApk: File
    ): File = withContext(Dispatchers.IO) {
        val workDir = File(context.cacheDir, "love_export_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val gameLove = File(workDir, "game.love")
            Love2dRunner.zipDirectory(projectDir, gameLove)

            val unsignedApk = File(workDir, "unsigned.apk")
            ZipOutputStream(BufferedOutputStream(FileOutputStream(unsignedApk))).use { zos ->
                // Bundle game.love into assets/game.love
                zos.putNextEntry(ZipEntry("assets/game.love"))
                FileInputStream(gameLove).use { it.copyTo(zos) }
                zos.closeEntry()

                // Bundle love-export/classes.dex
                zos.putNextEntry(ZipEntry("classes.dex"))
                context.assets.open("love-export/classes.dex").use { it.copyTo(zos) }
                zos.closeEntry()

                // Bundle native libraries for selected ABIs
                for (abi in config.abis) {
                    val libs = context.assets.list("love-export/libs/$abi").orEmpty()
                    for (lib in libs) {
                        zos.putNextEntry(ZipEntry("lib/$abi/$lib"))
                        context.assets.open("love-export/libs/$abi/$lib").use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }

            // Sign using bundled debug.keystore if PKCS12/BKS-compatible, otherwise output unsigned APK
            val signed = runCatching {
                val ksFile = File(workDir, "debug.keystore")
                context.assets.open("love-export/debug.keystore").use { input ->
                    ksFile.outputStream().use { input.copyTo(it) }
                }
                val ks = KeyStore.getInstance(KeyStore.getDefaultType())
                FileInputStream(ksFile).use { ks.load(it, "android".toCharArray()) }
                val alias = ks.aliases().nextElement()
                val key = ks.getKey(alias, "android".toCharArray()) as PrivateKey
                val certs = ks.getCertificateChain(alias).map { it as X509Certificate }

                val signerConfig = ApkSigner.SignerConfig.Builder(alias, key, certs).build()
                ApkSigner.Builder(listOf(signerConfig))
                    .setInputApk(unsignedApk)
                    .setOutputApk(outputApk)
                    .setV1SigningEnabled(true)
                    .setV2SigningEnabled(true)
                    .build()
                    .sign()
                true
            }.getOrDefault(false)

            if (!signed) {
                unsignedApk.copyTo(outputApk, overwrite = true)
            }
            outputApk
        } finally {
            workDir.deleteRecursively()
        }
    }

    fun defaultConfigFor(projectDir: File): LoveExportConfig {
        val title = ProjectConf.readWindowTitle(projectDir) ?: projectDir.name
        val pkg = ProjectConf.readPackageName(projectDir)
            ?: "com.love2d.${projectDir.name.lowercase().replace(Regex("[^a-z0-9]"), "")}"
        return LoveExportConfig(appName = title, packageName = pkg)
    }
}
