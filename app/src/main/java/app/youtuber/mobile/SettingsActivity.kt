package app.youtuber.mobile

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {
    private lateinit var page: LinearLayout
    private lateinit var palette: ThemePalette

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        palette = ThemePalette.from(this)
        palette.applyTo(this)

        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(28))
            setBackgroundColor(palette.background)
        }
        setContentView(ScrollView(this).apply { addView(page) })

        page.addView(TextView(this).apply {
            text = "Settings"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.text)
            setPadding(0, 0, 0, dp(8))
        })
        page.addView(TextView(this).apply {
            text = "Personalise how Youtuber looks and opens websites."
            textSize = 14f
            setTextColor(palette.muted)
            setPadding(0, 0, 0, dp(20))
        })

        addSection("Appearance")
        addOption("Theme", themeSummary(), "Choose system default, light or dark appearance.") { chooseTheme() }

        addSection("Website compatibility")
        addOption(
            "User-agent",
            userAgentSummary(),
            "Choose the device WebView identity, request a desktop layout, or enter a custom user-agent."
        ) { chooseUserAgent() }
        addOption(
            "Edit custom user-agent",
            "Only used when Custom is selected",
            "A user-agent changes how a website identifies the browser. It does not upgrade the phone's WebView engine."
        ) { editCustomUserAgent() }

        addSection("Privacy and storage")
        addOption(
            "Clear browsing history",
            "Remove locally stored visited-page entries",
            "Bookmarks and website cookies are not removed."
        ) {
            AlertDialog.Builder(this)
                .setTitle("Clear browsing history?")
                .setMessage("This removes the recent-pages list stored by Youtuber on this device.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear") { _, _ ->
                    BrowserDataStore.clearHistory(this)
                    Toast.makeText(this, "Browsing history cleared", Toast.LENGTH_SHORT).show()
                }
                .show()
        }

        page.addView(TextView(this).apply {
            text = "Youtuber does not inject scripts into YouTube. The selected user-agent and theme are stored locally on this device."
            textSize = 12f
            setTextColor(palette.muted)
            setPadding(dp(4), dp(18), dp(4), 0)
        })
    }

    private fun addSection(label: String) {
        page.addView(TextView(this).apply {
            text = label.uppercase()
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.accent)
            setPadding(dp(3), dp(12), 0, dp(7))
        })
    }

    private fun addOption(title: String, summary: String, description: String, onClick: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(palette.panel, 16)
            setPadding(dp(15), dp(14), dp(15), dp(14))
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        card.addView(TextView(this).apply {
            text = title
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.text)
        })
        card.addView(TextView(this).apply {
            text = summary
            textSize = 12.5f
            setTextColor(palette.accent)
            setPadding(0, dp(5), 0, dp(3))
        })
        card.addView(TextView(this).apply {
            text = description
            textSize = 12f
            setTextColor(palette.muted)
        })
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, 0, 0, dp(9))
        page.addView(card, params)
    }

    private fun chooseTheme() {
        val labels = arrayOf("System default", "Dark", "Light")
        val values = arrayOf(AppPrefs.THEME_SYSTEM, AppPrefs.THEME_DARK, AppPrefs.THEME_LIGHT)
        val current = AppPrefs.get(this).getString(AppPrefs.KEY_THEME, AppPrefs.THEME_SYSTEM)
        val selected = values.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("App theme")
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                AppPrefs.get(this).edit().putString(AppPrefs.KEY_THEME, values[which]).apply()
                dialog.dismiss()
                recreate()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun chooseUserAgent() {
        val labels = arrayOf("Device default (recommended)", "Desktop website", "Custom user-agent")
        val values = arrayOf(AppPrefs.UA_DEVICE, AppPrefs.UA_DESKTOP, AppPrefs.UA_CUSTOM)
        val current = AppPrefs.get(this).getString(AppPrefs.KEY_USER_AGENT_MODE, AppPrefs.UA_DEVICE)
        val selected = values.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Website user-agent")
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                AppPrefs.get(this).edit().putString(AppPrefs.KEY_USER_AGENT_MODE, values[which]).apply()
                dialog.dismiss()
                Toast.makeText(this, "User-agent saved. Reopen the website to apply it.", Toast.LENGTH_LONG).show()
                recreate()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun editCustomUserAgent() {
        val edit = EditText(this).apply {
            setText(AppPrefs.get(this@SettingsActivity).getString(AppPrefs.KEY_CUSTOM_USER_AGENT, ""))
            hint = "Paste a custom user-agent string"
            textSize = 13f
            setSingleLine(false)
            minLines = 3
            maxLines = 5
        }
        val container = LinearLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(edit, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        AlertDialog.Builder(this)
            .setTitle("Custom user-agent")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Clear") { _, _ ->
                AppPrefs.get(this).edit().remove(AppPrefs.KEY_CUSTOM_USER_AGENT).apply()
                Toast.makeText(this, "Custom user-agent cleared", Toast.LENGTH_SHORT).show()
                recreate()
            }
            .setPositiveButton("Save") { _, _ ->
                val value = edit.text.toString().trim()
                if (value.isBlank()) {
                    Toast.makeText(this, "Enter a user-agent first", Toast.LENGTH_SHORT).show()
                } else {
                    AppPrefs.get(this).edit()
                        .putString(AppPrefs.KEY_CUSTOM_USER_AGENT, value)
                        .putString(AppPrefs.KEY_USER_AGENT_MODE, AppPrefs.UA_CUSTOM)
                        .apply()
                    Toast.makeText(this, "Custom user-agent saved", Toast.LENGTH_SHORT).show()
                    recreate()
                }
            }
            .show()
    }

    private fun themeSummary(): String = when (AppPrefs.get(this).getString(AppPrefs.KEY_THEME, AppPrefs.THEME_SYSTEM)) {
        AppPrefs.THEME_DARK -> "Dark"
        AppPrefs.THEME_LIGHT -> "Light"
        else -> "System default"
    }

    private fun userAgentSummary(): String = when (AppPrefs.get(this).getString(AppPrefs.KEY_USER_AGENT_MODE, AppPrefs.UA_DEVICE)) {
        AppPrefs.UA_DESKTOP -> "Desktop website"
        AppPrefs.UA_CUSTOM -> "Custom user-agent"
        else -> "Device default (recommended)"
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
