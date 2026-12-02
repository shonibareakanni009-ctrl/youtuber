package app.youtuber.mobile

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var page: LinearLayout
    private lateinit var palette: ThemePalette

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::page.isInitialized) render()
    }

    private fun render() {
        palette = ThemePalette.from(this)
        palette.applyTo(this)
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
            setPadding(dp(20), dp(18), dp(20), dp(26))
        }
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(page, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        })

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.youtuber_icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        brandRow.addView(logo, LinearLayout.LayoutParams(dp(58), dp(58)))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brandText.addView(text("Youtuber", 25f, palette.text, true))
        brandText.addView(text("Your video corner", 13f, palette.muted, false))
        brandRow.addView(brandText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        brandRow.addView(actionLabel("Settings") { openSettings() })
        page.addView(brandRow)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(palette.elevated, 23)
            setPadding(dp(19), dp(20), dp(19), dp(19))
        }
        hero.addView(text("One place for the videos you love.", 24f, palette.text, true))
        hero.addView(text(
            "Open YouTube or YouTube Music in a simple in-app browser. No extra scripts are injected into the websites.",
            13.5f, palette.muted, false
        ).apply { setPadding(0, dp(9), 0, 0) })
        hero.addView(text("ANDROID 7+  •  WEBVIEW", 10.5f, palette.accent, true).apply {
            setPadding(0, dp(14), 0, 0)
        })
        val heroParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        heroParams.setMargins(0, dp(21), 0, dp(22))
        page.addView(hero, heroParams)

        val lastUrl = BrowserDataStore.lastUrl(this)
        if (lastUrl != null) {
            page.addView(sectionTitle("Continue browsing"))
            page.addView(serviceCard(
                BrowserDataStore.lastTitle(this),
                lastUrl,
                "↗",
                palette.accent
            ) { openBrowser(lastUrl, BrowserDataStore.lastTitle(this)) })
        }

        page.addView(sectionTitle("Choose where to go"))
        page.addView(serviceCard(
            "YouTube",
            "Mobile YouTube · m.youtube.com",
            "▶",
            android.graphics.Color.rgb(242, 53, 69)
        ) { openBrowser("https://m.youtube.com/", "YouTube") })
        page.addView(serviceCard(
            "YouTube Music",
            "Music, mixes and playlists · music.youtube.com",
            "♫",
            android.graphics.Color.rgb(220, 65, 88)
        ) { openBrowser("https://music.youtube.com/", "YouTube Music") })
        page.addView(serviceCard(
            "YouTube desktop site",
            "Open the regular youtube.com website",
            "▣",
            android.graphics.Color.rgb(83, 112, 235)
        ) { openBrowser("https://www.youtube.com/", "YouTube") })

        page.addView(sectionTitle("Your library"))
        page.addView(serviceCard(
            "Bookmarks",
            "Saved pages · ${BrowserDataStore.bookmarks(this).size} saved",
            "★",
            android.graphics.Color.rgb(221, 153, 45)
        ) { openLibrary(LibraryActivity.TYPE_BOOKMARKS) })
        page.addView(serviceCard(
            "Recently visited",
            "Your browsing history · ${BrowserDataStore.history(this).size} pages",
            "◷",
            android.graphics.Color.rgb(74, 145, 150)
        ) { openLibrary(LibraryActivity.TYPE_HISTORY) })

        val note = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(palette.panel, 17)
            setPadding(dp(15), dp(14), dp(15), dp(14))
        }
        note.addView(text("A note about older phones", 14f, palette.text, true))
        note.addView(text(
            "Youtuber uses the Android System WebView installed on the phone. Updating Android System WebView or Chrome may improve playback and website compatibility. A user-agent change cannot upgrade that engine.",
            12f, palette.muted, false
        ).apply { setPadding(0, dp(6), 0, 0) })
        val noteParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        noteParams.setMargins(0, dp(18), 0, dp(4))
        page.addView(note, noteParams)

        page.addView(text(
            "Youtuber is an independent browser app and is not affiliated with YouTube or Google.",
            10.5f, palette.muted, false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(16), dp(8), dp(4))
        })
    }

    private fun serviceCard(title: String, subtitle: String, symbol: String, color: Int, action: () -> Unit): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(palette.panel, 17)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            elevation = dp(1).toFloat()
        }
        val icon = TextView(this).apply {
            text = symbol
            textSize = 22f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(color, 13)
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(icon, LinearLayout.LayoutParams(dp(49), dp(49)))
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, dp(7), 0)
        }
        labels.addView(text(title, 15f, palette.text, true))
        labels.addView(text(subtitle, 11.5f, palette.muted, false).apply { setPadding(0, dp(4), 0, 0) })
        card.addView(labels, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(text("›", 27f, palette.muted, false).apply { gravity = Gravity.CENTER })
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, dp(8), 0, 0)
        card.layoutParams = params
        return card
    }

    private fun sectionTitle(value: String): TextView = text(value, 15.5f, palette.text, true).apply {
        setPadding(dp(2), dp(16), 0, dp(3))
    }

    private fun actionLabel(value: String, action: () -> Unit) = TextView(this).apply {
        text = value
        textSize = 12f
        setTextColor(palette.accent)
        setPadding(dp(8), dp(10), 0, dp(10))
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun openBrowser(url: String, title: String) {
        startActivity(Intent(this, BrowserActivity::class.java).apply {
            putExtra(BrowserActivity.EXTRA_URL, url)
            putExtra(BrowserActivity.EXTRA_TITLE, title)
        })
    }

    private fun openLibrary(type: String) {
        startActivity(Intent(this, LibraryActivity::class.java).putExtra(LibraryActivity.EXTRA_TYPE, type))
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
