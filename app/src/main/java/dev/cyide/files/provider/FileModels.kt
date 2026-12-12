package dev.cyide.files.provider

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

data class FileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val childCount: Int = 0,
    val isHidden: Boolean = name.startsWith("."),
    val mimeType: String = "*/*"
)

enum class SortField { NAME, SIZE, DATE, TYPE }
enum class SortOrder { ASC, DESC }
enum class ViewMode { LIST, GRID }
enum class ClipboardOperation { COPY, CUT }

object ClipboardState {
    var operation: ClipboardOperation? = null
    val paths: MutableList<String> = mutableListOf()

    fun set(op: ClipboardOperation, items: List<String>) {
        operation = op
        paths.clear()
        paths.addAll(items)
    }

    fun clear() {
        operation = null
        paths.clear()
    }

    fun hasItems(): Boolean = operation != null && paths.isNotEmpty()
}

data class HistoryEntry(
    val path: String,
    val title: String,
    val timestamp: Long
)

object HistoryManager {
    private const val PREF_NAME = "rs_visit_history"
    private const val KEY_ENTRIES = "entries_json"
    private const val MAX_ENTRIES = 100
    private val gson = Gson()

    fun recordVisit(context: Context, path: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val list = getHistory(context).toMutableList()
        list.removeAll { it.path == path }
        val title = File(path).name.ifEmpty { path }
        list.add(0, HistoryEntry(path, title, System.currentTimeMillis()))
        if (list.size > MAX_ENTRIES) {
            list.subList(MAX_ENTRIES, list.size).clear()
        }
        prefs.edit().putString(KEY_ENTRIES, gson.toJson(list)).apply()
    }

    fun getHistory(context: Context): List<HistoryEntry> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        val type = object : TypeToken<List<HistoryEntry>>() {}.type
        return runCatching { gson.fromJson<List<HistoryEntry>>(json, type) }.getOrDefault(emptyList())
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

object PreferencesManager {
    private const val PREF_NAME = "rs_settings"
    const val KEY_SHOW_HIDDEN = "show_hidden_files"
    const val KEY_SORT_FIELD = "sort_field"
    const val KEY_SORT_ORDER = "sort_order"
    const val KEY_VIEW_MODE = "view_mode"
    const val KEY_CONFIRM_DELETE = "confirm_delete"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun showHidden(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOW_HIDDEN, false)
    fun setShowHidden(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_SHOW_HIDDEN, value).apply()

    fun confirmDelete(context: Context): Boolean = prefs(context).getBoolean(KEY_CONFIRM_DELETE, true)
    fun setConfirmDelete(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_CONFIRM_DELETE, value).apply()

    fun getSortField(context: Context): SortField =
        runCatching { SortField.valueOf(prefs(context).getString(KEY_SORT_FIELD, SortField.NAME.name)!!) }
            .getOrDefault(SortField.NAME)

    fun setSortField(context: Context, field: SortField) =
        prefs(context).edit().putString(KEY_SORT_FIELD, field.name).apply()

    fun getSortOrder(context: Context): SortOrder =
        runCatching { SortOrder.valueOf(prefs(context).getString(KEY_SORT_ORDER, SortOrder.ASC.name)!!) }
            .getOrDefault(SortOrder.ASC)

    fun setSortOrder(context: Context, order: SortOrder) =
        prefs(context).edit().putString(KEY_SORT_ORDER, order.name).apply()

    fun getViewMode(context: Context): ViewMode =
        runCatching { ViewMode.valueOf(prefs(context).getString(KEY_VIEW_MODE, ViewMode.LIST.name)!!) }
            .getOrDefault(ViewMode.LIST)

    fun setViewMode(context: Context, mode: ViewMode) =
        prefs(context).edit().putString(KEY_VIEW_MODE, mode.name).apply()
}

object ThemeManager {
    private const val PREF_NAME = "rs_theme"
    private const val KEY_THEME = "app_theme"
    const val THEME_SYSTEM = "system"
    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"
    const val THEME_BLACK = "black"

    fun getTheme(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, THEME_DARK) ?: THEME_DARK

    fun setTheme(context: Context, theme: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_THEME, theme).apply()
        applySavedTheme(context)
    }

    fun applySavedTheme(context: Context) {
        when (getTheme(context)) {
            THEME_LIGHT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            THEME_DARK, THEME_BLACK -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }
}
