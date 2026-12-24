package ir.vandad.upgrade.data.settings

import android.content.Context
import ir.vandad.upgrade.data.model.ProgressStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Local app settings stored in SharedPreferences. */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _defaultProgressStyle = MutableStateFlow(readProgressStyle())
    val defaultProgressStyle: StateFlow<ProgressStyle> = _defaultProgressStyle.asStateFlow()

    fun setDefaultProgressStyle(style: ProgressStyle) {
        prefs.edit().putString(KEY_DEFAULT_PROGRESS_STYLE, style.name).apply()
        _defaultProgressStyle.value = style
    }

    private fun readProgressStyle(): ProgressStyle {
        val stored = prefs.getString(KEY_DEFAULT_PROGRESS_STYLE, null)
        return ProgressStyle.entries.firstOrNull { it.name == stored } ?: ProgressStyle.CIRCLE
    }

    private companion object {
        const val PREFS_NAME = "upgrade_settings"
        const val KEY_DEFAULT_PROGRESS_STYLE = "default_progress_style"
    }
}
