package app.youtuber.mobile

import android.app.Activity
import android.content.Intent
import android.graphics.Color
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
    private val background = Color.rgb(16, 19, 27)
    private val panel = Color.rgb(27, 32, 44)
    private val muted = Color.rgb(166, 174, 190)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(dp(22), dp(18), dp(22), dp(24))
            fitsSystemWindows = true
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(page, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        setContentView(scroll)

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
        brandText.addView(text("Youtuber", 25f, Color.WHITE, true))
        brandText.addView(text("Your video corner", 13f, muted, false))
        brandRow.addView(brandText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        page.addView(brandRow)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.rgb(34, 38, 52), 24)
            setPadding(dp(20), dp(22), dp(20), dp(22))
        }
        val heroTitle = text("One place for the videos you love.", 25f, Color.WHITE, true)
        heroTitle.setLineSpacing(dp(2).toFloat(), 1.0f)
        hero.addView(heroTitle)
        val heroDesc = text(
            "Open YouTube or YouTube Music in a simple in-app browser. No extra scripts are injected into the websites.",
            14f, muted, false
        )
        heroDesc.setPadding(0, dp(10), 0, 0)
        hero.addView(heroDesc)
        val status = text("ANDROID 7+  •  WEBVIEW", 11f, Color.rgb(255, 190, 196), true)
        status.setPadding(0, dp(18), 0, 0)
        hero.addView(status)
        val heroParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        heroParams.setMargins(0, dp(26), 0, dp(24))
        page.addView(hero, heroParams)

        page.addView(sectionTitle("Choose where to go"))
        page.addView(serviceCard(
            "YouTube",
            "Mobile YouTube · m.youtube.com",
            "▶",
            Color.rgb(242, 53, 69)
        ) { openBrowser("https://m.youtube.com/", "YouTube") })
        page.addView(serviceCard(
            "YouTube Music",
            "Music, mixes and playlists · music.youtube.com",
            "♫",
            Color.rgb(255, 91, 104)
        ) { openBrowser("https://music.youtube.com/", "YouTube Music") })
        page.addView(serviceCard(
            "YouTube desktop site",
            "Open the regular youtube.com website",
            "▣",
            Color.rgb(93, 119, 255)
        ) { openBrowser("https://www.youtube.com/", "YouTube") })

        val note = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 18)
            setPadding(dp(16), dp(15), dp(16), dp(15))
        }
        note.addView(text("A note about older phones", 14f, Color.WHITE, true))
        val noteBody = text(
            "Youtuber uses the Android System WebView installed on the phone. Updating Android System WebView or Chrome may improve playback and website compatibility.",
            12.5f, muted, false
        )
        noteBody.setPadding(0, dp(7), 0, 0)
        note.addView(noteBody)
        val noteParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        noteParams.setMargins(0, dp(18), 0, dp(6))
        page.addView(note, noteParams)

        val footer = text("Youtuber is an independent browser app and is not affiliated with YouTube or Google.", 11f, muted, false)
        footer.gravity = Gravity.CENTER
        footer.setPadding(dp(8), dp(18), dp(8), dp(4))
        page.addView(footer)
    }

    private fun serviceCard(title: String, subtitle: String, symbol: String, color: Int, action: () -> Unit): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(panel, 18)
            setPadding(dp(15), dp(15), dp(15), dp(15))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            elevation = dp(2).toFloat()
        }
        val icon = TextView(this).apply {
            text = symbol
            textSize = 23f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(color, 14)
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)))
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, dp(8), 0)
        }
        labels.addView(text(title, 16f, Color.WHITE, true))
        val small = text(subtitle, 12f, muted, false)
        small.setPadding(0, dp(5), 0, 0)
        labels.addView(small)
        card.addView(labels, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(text("›", 28f, muted, false).apply { gravity = Gravity.CENTER })
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, dp(10), 0, 0)
        return card.also { it.layoutParams = params }
    }

    private fun sectionTitle(value: String): TextView = text(value, 16f, Color.WHITE, true).apply {
        setPadding(dp(2), 0, 0, dp(5))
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
