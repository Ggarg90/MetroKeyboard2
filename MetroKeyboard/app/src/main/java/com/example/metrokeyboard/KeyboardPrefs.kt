package com.example.metrokeyboard

import android.content.Context

object KeyboardPrefs {
    private const val PREFS_NAME = "metro_keyboard_prefs"

    const val KEY_ACCENT_COLOR = "accent_color"
    const val KEY_CURSOR_GLIDE = "cursor_glide_enabled"
    const val KEY_SWIPE_DELETE = "swipe_delete_enabled"
    const val KEY_ROW_HEIGHT_DP = "row_height_dp"
    const val KEY_WIDTH_INSET_DP = "width_inset_dp"

    val ACCENT_PRESETS = listOf(
        "Cobalt" to 0xFF0078D7.toInt(),
        "Crimson" to 0xFFE51400.toInt(),
        "Emerald" to 0xFF008A00.toInt(),
        "Amber" to 0xFFF0A30A.toInt(),
        "Violet" to 0xFF6A00FF.toInt(),
        "Magenta" to 0xFFD80073.toInt()
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun accentColor(context: Context): Int =
        prefs(context).getInt(KEY_ACCENT_COLOR, ACCENT_PRESETS.first().second)

    fun setAccentColor(context: Context, color: Int) =
        prefs(context).edit().putInt(KEY_ACCENT_COLOR, color).apply()

    fun isCursorGlideEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CURSOR_GLIDE, true)

    fun setCursorGlideEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_CURSOR_GLIDE, enabled).apply()

    fun isSwipeDeleteEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SWIPE_DELETE, true)

    fun setSwipeDeleteEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SWIPE_DELETE, enabled).apply()

    fun rowHeightDp(context: Context): Int =
        prefs(context).getInt(KEY_ROW_HEIGHT_DP, 52).coerceIn(40, 74)

    fun setRowHeightDp(context: Context, dp: Int) =
        prefs(context).edit().putInt(KEY_ROW_HEIGHT_DP, dp.coerceIn(40, 74)).apply()

    fun widthInsetDp(context: Context): Int =
        prefs(context).getInt(KEY_WIDTH_INSET_DP, 4).coerceIn(0, 48)

    fun setWidthInsetDp(context: Context, dp: Int) =
        prefs(context).edit().putInt(KEY_WIDTH_INSET_DP, dp.coerceIn(0, 48)).apply()
}
