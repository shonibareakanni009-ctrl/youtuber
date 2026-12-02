package app.youtuber.mobile

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.View

object AppPrefs {
    private const val FILE = "youtuber_preferences"
    const val KEY_THEME = "theme_mode"
    const val KEY_USER_AGENT_MODE = "user_agent_mode"
    const val KEY_CUSTOM_USER_AGENT = "custom_user_agent"
    const val THEME_SYSTEM = "system"
    const val THEME_DARK = "dark"
    const val THEME_LIGHT = "light"
    const val UA_DEVICE = "device"
    const val UA_DESKTOP = "desktop"
    const val UA_CUSTOM = "custom"

    fun get(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isDark(context: Context): Boolean {
        return when (get(context).getString(KEY_THEME, THEME_SYSTEM)) {
            THEME_DARK -> true
            THEME_LIGHT -> false
            else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun userAgent(context: Context): String? {
        val prefs = get(context)
        return when (prefs.getString(KEY_USER_AGENT_MODE, UA_DEVICE)) {
            UA_DESKTOP -> DESKTOP_USER_AGENT
            UA_CUSTOM -> prefs.getString(KEY_CUSTOM_USER_AGENT, null)?.trim()?.takeIf { it.isNotEmpty() }
            else -> null
        }
    }

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
}

data class ThemePalette(
    val background: Int,
    val panel: Int,
    val elevated: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val statusBar: Int
) {
    fun applyTo(activity: Activity) {
        activity.window.statusBarColor = statusBar
        activity.window.navigationBarColor = if (!AppPrefs.isDark(activity) && Build.VERSION.SDK_INT < 26) {
            android.graphics.Color.rgb(16, 19, 27)
        } else background
        var flags = 0
        if (!AppPrefs.isDark(activity)) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= 26) flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        activity.window.decorView.systemUiVisibility = flags
    }

    companion object {
        fun from(context: Context): ThemePalette = if (AppPrefs.isDark(context)) {
            ThemePalette(
                background = android.graphics.Color.rgb(16, 19, 27),
                panel = android.graphics.Color.rgb(27, 32, 44),
                elevated = android.graphics.Color.rgb(36, 42, 57),
                text = android.graphics.Color.WHITE,
                muted = android.graphics.Color.rgb(166, 174, 190),
                accent = android.graphics.Color.rgb(242, 53, 69),
                statusBar = android.graphics.Color.rgb(12, 14, 20)
            )
        } else {
            ThemePalette(
                background = android.graphics.Color.rgb(247, 248, 251),
                panel = android.graphics.Color.WHITE,
                elevated = android.graphics.Color.rgb(235, 238, 245),
                text = android.graphics.Color.rgb(27, 31, 40),
                muted = android.graphics.Color.rgb(95, 103, 117),
                accent = android.graphics.Color.rgb(220, 39, 55),
                statusBar = android.graphics.Color.rgb(239, 241, 246)
            )
        }
    }
}
