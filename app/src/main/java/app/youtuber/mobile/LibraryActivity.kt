package app.youtuber.mobile

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class LibraryActivity : Activity() {
    companion object {
        const val EXTRA_TYPE = "app.youtuber.mobile.LIBRARY_TYPE"
        const val TYPE_BOOKMARKS = "bookmarks"
        const val TYPE_HISTORY = "history"
    }

    private lateinit var content: LinearLayout
    private lateinit var palette: ThemePalette
    private val type: String by lazy { intent.getStringExtra(EXTRA_TYPE) ?: TYPE_BOOKMARKS }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        palette = ThemePalette.from(this)
        palette.applyTo(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(26))
            setBackgroundColor(palette.background)
        }
        setContentView(ScrollView(this).apply { addView(content) })
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) render()
    }

    private fun render() {
        content.removeAllViews()
        val isHistory = type == TYPE_HISTORY
        content.addView(TextView(this).apply {
            text = if (isHistory) "Recently visited" else "Bookmarks"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.text)
            setPadding(0, 0, 0, dp(6))
        })
        content.addView(TextView(this).apply {
            text = if (isHistory) "Pages opened in Youtuber on this device" else "Your saved pages, stored on this device"
            textSize = 13f
            setTextColor(palette.muted)
            setPadding(0, 0, 0, dp(18))
        })

        val entries = if (isHistory) BrowserDataStore.history(this) else BrowserDataStore.bookmarks(this)
        if (isHistory && entries.isNotEmpty()) {
            content.addView(TextView(this).apply {
                text = "Clear history"
                textSize = 13f
                setTextColor(palette.accent)
                gravity = Gravity.END
                setPadding(0, 0, 0, dp(12))
                setOnClickListener {
                    AlertDialog.Builder(this@LibraryActivity)
                        .setTitle("Clear browsing history?")
                        .setMessage("This only clears the recent-pages list stored by Youtuber.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Clear") { _, _ ->
                            BrowserDataStore.clearHistory(this@LibraryActivity)
                            render()
                        }.show()
                }
            })
        }

        if (entries.isEmpty()) {
            content.addView(TextView(this).apply {
                text = if (isHistory) "Nothing visited yet. Pages you open will appear here." else "No bookmarks yet. Tap the star in the browser to save a page."
                textSize = 14f
                setTextColor(palette.muted)
                background = rounded(palette.panel, 16)
                setPadding(dp(18), dp(18), dp(18), dp(18))
            })
            return
        }

        entries.forEach { entry ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(palette.panel, 16)
                setPadding(dp(14), dp(13), dp(14), dp(12))
                isClickable = true
                isFocusable = true
                setOnClickListener { openPage(entry.url, entry.title) }
            }
            card.addView(TextView(this).apply {
                text = entry.title.ifBlank { entry.url }
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(palette.text)
                maxLines = 2
            })
            card.addView(TextView(this).apply {
                text = entry.url
                textSize = 11f
                setTextColor(palette.muted)
                maxLines = 2
                setPadding(0, dp(5), 0, dp(9))
            })
            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }
            actions.addView(actionText("Open") { openPage(entry.url, entry.title) })
            actions.addView(actionText(if (isHistory) "Remove" else "Unbookmark") {
                if (isHistory) BrowserDataStore.removeHistoryItem(this@LibraryActivity, entry.url)
                else BrowserDataStore.removeBookmark(this@LibraryActivity, entry.url)
                Toast.makeText(this@LibraryActivity, "Removed", Toast.LENGTH_SHORT).show()
                render()
            })
            card.addView(actions)
            val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            params.setMargins(0, 0, 0, dp(10))
            content.addView(card, params)
        }
    }

    private fun openPage(url: String, title: String) {
        startActivity(Intent(this, BrowserActivity::class.java).apply {
            putExtra(BrowserActivity.EXTRA_URL, url)
            putExtra(BrowserActivity.EXTRA_TITLE, title)
        })
    }

    private fun actionText(label: String, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 12f
        setTextColor(palette.accent)
        setPadding(dp(12), dp(6), dp(4), dp(4))
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
