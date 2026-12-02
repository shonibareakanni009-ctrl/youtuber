package app.youtuber.mobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Local-only bookmarks, history, and last-session state. Nothing is uploaded to a server. */
object BrowserDataStore {
    private const val FILE = "youtuber_browser_data"
    private const val KEY_BOOKMARKS = "bookmarks"
    private const val KEY_HISTORY = "history"
    private const val KEY_LAST_URL = "last_url"
    private const val KEY_LAST_TITLE = "last_title"
    private const val MAX_HISTORY = 100

    data class PageEntry(val title: String, val url: String, val visitedAt: Long)

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    @Synchronized
    fun addHistory(context: Context, title: String, url: String) {
        if (!isWebUrl(url)) return
        val old = readEntries(context, KEY_HISTORY).filterNot { it.url == url }
        val updated = listOf(PageEntry(title.ifBlank { url }, url, System.currentTimeMillis())) + old
        writeEntries(context, KEY_HISTORY, updated.take(MAX_HISTORY))
        saveSession(context, title, url)
    }

    fun bookmarks(context: Context): List<PageEntry> = readEntries(context, KEY_BOOKMARKS)
    fun history(context: Context): List<PageEntry> = readEntries(context, KEY_HISTORY)

    @Synchronized
    fun toggleBookmark(context: Context, title: String, url: String): Boolean {
        if (!isWebUrl(url)) return false
        val current = readEntries(context, KEY_BOOKMARKS).toMutableList()
        val existing = current.indexOfFirst { it.url == url }
        if (existing >= 0) {
            current.removeAt(existing)
            writeEntries(context, KEY_BOOKMARKS, current)
            return false
        }
        current.add(0, PageEntry(title.ifBlank { url }, url, System.currentTimeMillis()))
        writeEntries(context, KEY_BOOKMARKS, current)
        return true
    }

    fun isBookmarked(context: Context, url: String): Boolean =
        readEntries(context, KEY_BOOKMARKS).any { it.url == url }

    @Synchronized
    fun removeBookmark(context: Context, url: String) {
        writeEntries(context, KEY_BOOKMARKS, readEntries(context, KEY_BOOKMARKS).filterNot { it.url == url })
    }

    @Synchronized
    fun removeHistoryItem(context: Context, url: String) {
        writeEntries(context, KEY_HISTORY, readEntries(context, KEY_HISTORY).filterNot { it.url == url })
    }

    @Synchronized
    fun clearHistory(context: Context) {
        prefs(context).edit().remove(KEY_HISTORY).apply()
    }

    fun saveSession(context: Context, title: String, url: String) {
        if (!isWebUrl(url)) return
        prefs(context).edit()
            .putString(KEY_LAST_URL, url)
            .putString(KEY_LAST_TITLE, title.ifBlank { url })
            .apply()
    }

    fun lastUrl(context: Context): String? =
        prefs(context).getString(KEY_LAST_URL, null)?.takeIf { isWebUrl(it) }

    fun lastTitle(context: Context): String =
        prefs(context).getString(KEY_LAST_TITLE, "Continue browsing") ?: "Continue browsing"

    private fun isWebUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    private fun readEntries(context: Context, key: String): List<PageEntry> {
        val raw = prefs(context).getString(key, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val url = item.optString("url")
                    if (isWebUrl(url)) {
                        add(PageEntry(
                            title = item.optString("title", url),
                            url = url,
                            visitedAt = item.optLong("visitedAt", 0L)
                        ))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeEntries(context: Context, key: String, entries: List<PageEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject()
                .put("title", entry.title)
                .put("url", entry.url)
                .put("visitedAt", entry.visitedAt))
        }
        prefs(context).edit().putString(key, array.toString()).apply()
    }
}
