package app.youtuber.mobile

import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.URLUtil
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

class BrowserActivity : Activity() {
    companion object {
        const val EXTRA_URL = "app.youtuber.mobile.EXTRA_URL"
        const val EXTRA_TITLE = "app.youtuber.mobile.EXTRA_TITLE"
        private const val STATE_WEBVIEW = "webview_state"
    }

    private lateinit var webView: WebView
    private lateinit var pageTitle: TextView
    private lateinit var progress: ProgressBar
    private lateinit var toolbar: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var root: FrameLayout
    private lateinit var errorOverlay: LinearLayout
    private lateinit var bookmarkButton: TextView
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var previousSystemUiVisibility = 0
    private var wasFullscreenFlagSet = false
    private var startUrl = "https://m.youtube.com/"
    private var startTitle = "YouTube"
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var lastErrorWasOffline = false
    private var themeAtCreate = AppPrefs.THEME_SYSTEM
    private var userAgentAtCreate: String? = null
    private lateinit var palette: ThemePalette

    private data class PendingDownload(
        val url: String,
        val userAgent: String?,
        val contentDisposition: String?,
        val mimeType: String?,
        val contentLength: Long
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        palette = ThemePalette.from(this)
        themeAtCreate = AppPrefs.get(this).getString(AppPrefs.KEY_THEME, AppPrefs.THEME_SYSTEM) ?: AppPrefs.THEME_SYSTEM
        userAgentAtCreate = AppPrefs.userAgent(this)
        palette.applyTo(this)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        startUrl = intent.getStringExtra(EXTRA_URL) ?: startUrl
        startTitle = intent.getStringExtra(EXTRA_TITLE) ?: startTitle

        root = FrameLayout(this).apply { setBackgroundColor(palette.background) }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
            fitsSystemWindows = true
        }
        root.addView(column, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)

        toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setBackgroundColor(palette.background)
        }
        toolbar.addView(TextView(this).apply {
            text = "R"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(palette.accent, 10)
        }, LinearLayout.LayoutParams(dp(36), dp(36)))
        pageTitle = TextView(this).apply {
            text = startTitle
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.text)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(10), 0, dp(4), 0)
        }
        toolbar.addView(pageTitle, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bookmarkButton = actionText("☆", "Bookmark this page") { toggleBookmark() }
        toolbar.addView(bookmarkButton)
        toolbar.addView(actionText("⋮", "More options") { showBrowserMenu() })
        toolbar.addView(actionText("Home", "Return to Youtuber home") { finish() })
        column.addView(toolbar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)))

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(palette.accent)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(palette.background)
        }
        column.addView(progress, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))

        webView = WebView(this)
        webView.setBackgroundColor(palette.background)
        configureWebView()
        column.addView(webView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(palette.panel)
            setPadding(dp(5), dp(4), dp(5), dp(4))
        }
        bottomBar.addView(navButton("‹", "Back") { if (webView.canGoBack()) webView.goBack() })
        bottomBar.addView(navButton("›", "Forward") { if (webView.canGoForward()) webView.goForward() })
        bottomBar.addView(navButton("↻", "Reload") { reloadPage() })
        bottomBar.addView(navButton("⌂", "Start") { webView.loadUrl(startUrl) })
        bottomBar.addView(navButton("☰", "Library") { showLibraryChooser() })
        column.addView(bottomBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))

        errorOverlay = createErrorOverlay()
        root.addView(errorOverlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        errorOverlay.visibility = View.GONE

        val restored = savedInstanceState?.getBundle(STATE_WEBVIEW)?.let { webView.restoreState(it) != null } ?: false
        if (!restored) {
            if (hasInternet()) webView.loadUrl(startUrl) else showLoadError("No internet connection", true)
        }
        updateBookmarkButton()
    }

    @Suppress("SetJavaScriptEnabled")
    private fun configureWebView() {
        val settings = webView.settings
        // JavaScript is needed by YouTube itself. Youtuber never injects or evaluates custom scripts.
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.loadsImagesAutomatically = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = false
        settings.mediaPlaybackRequiresUserGesture = true
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        AppPrefs.userAgent(this)?.let { settings.userAgentString = it }

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val scheme = uri.scheme?.lowercase()
                if (scheme == "http" || scheme == "https") return false
                return openExternal(uri)
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                progress.visibility = View.VISIBLE
                progress.progress = 0
                errorOverlay.visibility = View.GONE
                lastErrorWasOffline = false
            }

            override fun onPageFinished(view: WebView, url: String) {
                progress.progress = 100
                val title = view.title?.takeIf { it.isNotBlank() } ?: startTitle
                pageTitle.text = title
                if (isWebUrl(url)) BrowserDataStore.addHistory(this@BrowserActivity, title, url)
                updateBookmarkButton()
                CookieManager.getInstance().flush()
                progress.postDelayed({ if (!isFinishing) progress.visibility = View.GONE }, 250)
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) {
                    val offline = !hasInternet()
                    showLoadError(if (offline) "No internet connection" else "This page could not be loaded", offline)
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: android.webkit.WebResourceResponse
            ) {
                if (request.isForMainFrame && errorResponse.statusCode >= 500) {
                    showLoadError("The website returned an error (${errorResponse.statusCode})", false)
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) pageTitle.text = title
            }

            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (customView != null) {
                    callback.onCustomViewHidden()
                    return
                }
                customViewCallback = callback
                previousSystemUiVisibility = window.decorView.systemUiVisibility
                wasFullscreenFlagSet = (window.attributes.flags and WindowManager.LayoutParams.FLAG_FULLSCREEN) != 0
                toolbar.visibility = View.GONE
                bottomBar.visibility = View.GONE
                progress.visibility = View.GONE

                val holder = FrameLayout(this@BrowserActivity).apply { setBackgroundColor(Color.BLACK) }
                holder.addView(view, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ))
                val exit = TextView(this@BrowserActivity).apply {
                    text = "✕"
                    textSize = 19f
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    background = rounded(Color.argb(185, 25, 28, 36), 24)
                    contentDescription = "Exit full-screen video"
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { leaveFullscreen(notifyPage = true) }
                }
                val exitParams = FrameLayout.LayoutParams(dp(46), dp(46), Gravity.TOP or Gravity.END)
                exitParams.setMargins(0, dp(16), dp(16), 0)
                holder.addView(exit, exitParams)

                window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    )
                root.addView(holder, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ))
                customView = holder
            }

            override fun onHideCustomView() {
                leaveFullscreen(notifyPage = false)
            }
        }

        webView.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            handleDownload(PendingDownload(url, userAgent, contentDisposition, mimeType, contentLength))
        })
    }

    private fun createErrorOverlay(): LinearLayout {
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundColor(palette.background)
        }
        overlay.addView(TextView(this).apply {
            text = "☁"
            textSize = 42f
            gravity = Gravity.CENTER
            setTextColor(palette.accent)
        })
        overlay.addView(TextView(this).apply {
            text = "We couldn't reach this page"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.text)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(7))
        })
        overlay.addView(TextView(this).apply {
            text = "Check your internet connection and try again."
            textSize = 13f
            setTextColor(palette.muted)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(18))
        })
        overlay.addView(TextView(this).apply {
            text = "Try again"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(palette.accent, 24)
            setPadding(dp(28), dp(12), dp(28), dp(12))
            isClickable = true
            isFocusable = true
            setOnClickListener { reloadPage() }
        })
        overlay.addView(TextView(this).apply {
            text = "Return to Youtuber home"
            textSize = 13f
            setTextColor(palette.accent)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(15), dp(12), dp(8))
            isClickable = true
            setOnClickListener { finish() }
        })
        return overlay
    }

    private fun showLoadError(message: String, offline: Boolean) {
        lastErrorWasOffline = offline
        progress.visibility = View.GONE
        errorOverlay.visibility = View.VISIBLE
        (errorOverlay.getChildAt(1) as? TextView)?.text =
            if (offline) "You're offline" else "We couldn't load this page"
        (errorOverlay.getChildAt(2) as? TextView)?.text = message
    }

    private fun reloadPage() {
        if (!hasInternet()) {
            showLoadError("No internet connection. Connect and try again.", true)
            Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show()
            return
        }
        errorOverlay.visibility = View.GONE
        val current = webView.url
        if (current.isNullOrBlank()) webView.loadUrl(startUrl) else webView.reload()
    }

    private fun hasInternet(): Boolean {
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun registerNetworkCallback() {
        if (networkCallback != null) return
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                runOnUiThread {
                    if (!isFinishing && !hasInternet() && webView.url.isNullOrBlank()) {
                        showLoadError("No internet connection", true)
                    }
                }
            }

            override fun onAvailable(network: Network) {
                updateOfflineMessageWhenOnline()
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    updateOfflineMessageWhenOnline()
                }
            }
        }
        try {
            manager.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        } catch (_: Exception) {
            networkCallback = null
        }
    }

    private fun updateOfflineMessageWhenOnline() {
        runOnUiThread {
            if (!isFinishing && lastErrorWasOffline && hasInternet()) {
                (errorOverlay.getChildAt(2) as? TextView)?.text =
                    "You're back online. Tap Try again to reload this page."
            }
        }
    }

    private fun unregisterNetworkCallback() {
        val callback = networkCallback ?: return
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        try { manager.unregisterNetworkCallback(callback) } catch (_: Exception) { }
        networkCallback = null
    }

    private fun toggleBookmark() {
        val url = webView.url ?: return
        val title = webView.title?.takeIf { it.isNotBlank() } ?: url
        val added = BrowserDataStore.toggleBookmark(this, title, url)
        updateBookmarkButton()
        Toast.makeText(this, if (added) "Saved to bookmarks" else "Removed from bookmarks", Toast.LENGTH_SHORT).show()
    }

    private fun updateBookmarkButton() {
        if (!::bookmarkButton.isInitialized) return
        val saved = webView.url?.let { BrowserDataStore.isBookmarked(this, it) } == true
        bookmarkButton.text = if (saved) "★" else "☆"
        bookmarkButton.contentDescription = if (saved) "Remove bookmark" else "Bookmark this page"
    }

    private fun showBrowserMenu() {
        val items = arrayOf("Bookmarks", "Recently visited", "Settings", "Reload page")
        AlertDialog.Builder(this)
            .setTitle("Youtuber")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> openLibrary(LibraryActivity.TYPE_BOOKMARKS)
                    1 -> openLibrary(LibraryActivity.TYPE_HISTORY)
                    2 -> startActivity(Intent(this, SettingsActivity::class.java))
                    3 -> reloadPage()
                }
            }
            .show()
    }

    private fun showLibraryChooser() {
        AlertDialog.Builder(this)
            .setTitle("Your library")
            .setItems(arrayOf("Bookmarks", "Recently visited")) { _, which ->
                openLibrary(if (which == 0) LibraryActivity.TYPE_BOOKMARKS else LibraryActivity.TYPE_HISTORY)
            }
            .show()
    }

    private fun openLibrary(type: String) {
        startActivity(Intent(this, LibraryActivity::class.java).putExtra(LibraryActivity.EXTRA_TYPE, type))
    }

    private fun handleDownload(download: PendingDownload) {
        if (!isWebUrl(download.url)) {
            Toast.makeText(this, "Only regular web-file downloads are supported.", Toast.LENGTH_LONG).show()
            return
        }
        val fileName = URLUtil.guessFileName(download.url, download.contentDisposition, download.mimeType)
        val readableSize = if (download.contentLength > 0) "\nSize: ${android.text.format.Formatter.formatShortFileSize(this, download.contentLength)}" else ""
        AlertDialog.Builder(this)
            .setTitle("Download file?")
            .setMessage("$fileName$readableSize\n\nThe file will be saved in Youtuber's app-specific Downloads folder. Video-stream extraction is not supported.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Download") { _, _ -> enqueueDownload(download, fileName) }
            .show()
    }

    private fun enqueueDownload(download: PendingDownload, fileName: String) {
        try {
            val request = DownloadManager.Request(Uri.parse(download.url)).apply {
                setTitle(fileName)
                setDescription("Downloading with Youtuber")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setAllowedOverRoaming(false)
                setDestinationInExternalFilesDir(this@BrowserActivity, Environment.DIRECTORY_DOWNLOADS, fileName)
                download.mimeType?.takeIf { it.isNotBlank() }?.let { setMimeType(it) }
                download.userAgent?.takeIf { it.isNotBlank() }?.let { addRequestHeader("User-Agent", it) }
                CookieManager.getInstance().getCookie(download.url)?.takeIf { it.isNotBlank() }?.let { addRequestHeader("Cookie", it) }
                webView.url?.takeIf { it.startsWith("https://") || it.startsWith("http://") }?.let { addRequestHeader("Referer", it) }
            }
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(this, "Download added. Check your notifications.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Could not start download: ${error.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun leaveFullscreen(notifyPage: Boolean) {
        val view = customView ?: return
        root.removeView(view)
        customView = null
        val callback = customViewCallback
        customViewCallback = null
        if (notifyPage) callback?.onCustomViewHidden()
        if (!wasFullscreenFlagSet) window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.decorView.systemUiVisibility = previousSystemUiVisibility
        toolbar.visibility = View.VISIBLE
        bottomBar.visibility = View.VISIBLE
        if (webView.progress < 100) progress.visibility = View.VISIBLE
    }

    private fun openExternal(uri: Uri): Boolean {
        return try {
            val intent = if (uri.scheme == "intent") Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
            else Intent(Intent.ACTION_VIEW, uri)
            if (intent.resolveActivity(packageManager) != null) startActivity(intent)
            else Toast.makeText(this, "No app found to open this link.", Toast.LENGTH_SHORT).show()
            true
        } catch (_: Exception) {
            Toast.makeText(this, "This link cannot be opened on this device.", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun actionText(label: String, description: String, action: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 14f
        setTextColor(palette.text)
        gravity = Gravity.CENTER
        contentDescription = description
        setPadding(dp(8), dp(8), dp(8), dp(8))
        setOnClickListener { action() }
    }

    private fun navButton(symbol: String, description: String, action: () -> Unit): View {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = description
            setOnClickListener { action() }
        }
        item.addView(TextView(this).apply {
            text = symbol
            textSize = 22f
            setTextColor(palette.text)
            gravity = Gravity.CENTER
        })
        item.addView(TextView(this).apply {
            text = description
            textSize = 9.5f
            setTextColor(palette.muted)
            gravity = Gravity.CENTER
        })
        return item.also {
            it.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun isWebUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        if (!::webView.isInitialized) return
        val selectedTheme = AppPrefs.get(this).getString(AppPrefs.KEY_THEME, AppPrefs.THEME_SYSTEM) ?: AppPrefs.THEME_SYSTEM
        if (selectedTheme != themeAtCreate) {
            recreate()
            return
        }
        val selectedUserAgent = AppPrefs.userAgent(this)
        if (selectedUserAgent != userAgentAtCreate) {
            webView.settings.userAgentString = selectedUserAgent ?: WebSettings.getDefaultUserAgent(this)
            userAgentAtCreate = selectedUserAgent
            webView.reload()
        }
    }

    override fun onStart() {
        super.onStart()
        registerNetworkCallback()
    }

    override fun onStop() {
        unregisterNetworkCallback()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val webViewState = Bundle()
        if (::webView.isInitialized) webView.saveState(webViewState)
        outState.putBundle(STATE_WEBVIEW, webViewState)
        webView.url?.let { url -> BrowserDataStore.saveSession(this, webView.title ?: startTitle, url) }
        super.onSaveInstanceState(outState)
    }

    override fun onPause() {
        if (::webView.isInitialized) {
            webView.url?.let { url -> BrowserDataStore.saveSession(this, webView.title ?: startTitle, url) }
            CookieManager.getInstance().flush()
        }
        super.onPause()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (customView != null) {
            leaveFullscreen(notifyPage = true)
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.webChromeClient = null
            webView.webViewClient = WebViewClient()
            webView.destroy()
        }
        super.onDestroy()
    }
}
