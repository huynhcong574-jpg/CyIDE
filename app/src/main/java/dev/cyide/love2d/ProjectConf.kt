package dev.cyide.love2d

import android.content.pm.ActivityInfo
import dev.cyide.app.R
import java.io.File

enum class ScreenOrientation(
    val confValue: String,
    val labelRes: Int,
    val descRes: Int,
    val androidOrientation: Int
) {
    AUTO("auto", R.string.orientation_auto, R.string.orientation_auto_desc, ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED),
    PORTRAIT("portrait", R.string.orientation_portrait, R.string.orientation_portrait_desc, ActivityInfo.SCREEN_ORIENTATION_PORTRAIT),
    LANDSCAPE("landscape", R.string.orientation_landscape, R.string.orientation_landscape_desc, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE),
    SENSOR_LANDSCAPE("sensorLandscape", R.string.orientation_sensor_landscape, R.string.orientation_sensor_landscape_desc, ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

    companion object {
        fun fromConf(value: String?): ScreenOrientation {
            return entries.firstOrNull { it.confValue.equals(value, ignoreCase = true) } ?: AUTO
        }
    }
}

object ProjectConf {
    private val PACKAGE_REGEX = Regex("""t\.packageName\s*=\s*["']([^"']+)["']""")
    private val TITLE_REGEX = Regex("""t\.window\.title\s*=\s*["']([^"']*)["']""")
    private val ORIENTATION_REGEX = Regex("""t\.screenOrientation\s*=\s*["']([^"']+)["']""")

    fun readValue(projectDir: File?, regex: Regex): String? {
        if (projectDir == null) return null
        val confFile = File(projectDir, "conf.lua")
        if (!confFile.isFile) return null
        return runCatching {
            regex.find(confFile.readText())?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun readPackageName(projectDir: File?): String? = readValue(projectDir, PACKAGE_REGEX)
    fun readWindowTitle(projectDir: File?): String? = readValue(projectDir, TITLE_REGEX)
    fun readOrientation(projectDir: File?): ScreenOrientation =
        ScreenOrientation.fromConf(readValue(projectDir, ORIENTATION_REGEX))
}
