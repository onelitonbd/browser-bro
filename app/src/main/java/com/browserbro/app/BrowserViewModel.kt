package com.browserbro.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.browserbro.app.ai.AgentLoop
import com.browserbro.app.ai.AiAction
import com.browserbro.app.ai.AiEngine
import com.browserbro.app.ai.ChatMessage
import com.browserbro.app.ai.GeminiEngine
import com.browserbro.app.ai.SharedPrefsHolder
import com.browserbro.app.browser.BrowserController
import com.browserbro.app.browser.BrowserTab
import com.browserbro.app.data.BookmarkEntity
import com.browserbro.app.data.BrowserDao
import com.browserbro.app.data.BrowserDatabase
import com.browserbro.app.data.HistoryEntity
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/**
 * Central state holder. Owns the browser controller and the AI agent loop and
 * exposes everything the Chrome-style UI needs.
 *
 * Tab objects are mutable and live inside [BrowserController]; the UI observes
 * [revision] to know when to re-read them.
 */
class BrowserViewModel(app: Application) : AndroidViewModel(app) {

    private val dao: BrowserDao = BrowserDatabase.get(app).browserDao()

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    private val engine: AiEngine = GeminiEngine(http, Gson())

    val browser = BrowserController(app)

    // ----------------------------------------------------------------
    // Observable UI state
    // ----------------------------------------------------------------

    /** Bumped whenever any tab changes (title, url, progress, list). */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _showChat = MutableStateFlow(false)
    val showChat: StateFlow<Boolean> = _showChat.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showMenu = MutableStateFlow(false)
    val showMenu: StateFlow<Boolean> = _showMenu.asStateFlow()

    private val _showTabSwitcher = MutableStateFlow(false)
    val showTabSwitcher: StateFlow<Boolean> = _showTabSwitcher.asStateFlow()

    private val _showHistory = MutableStateFlow(false)
    val showHistory: StateFlow<Boolean> = _showHistory.asStateFlow()

    private val _showBookmarks = MutableStateFlow(false)
    val showBookmarks: StateFlow<Boolean> = _showBookmarks.asStateFlow()

    private val _recentHistory = MutableStateFlow<List<HistoryEntity>>(emptyList())
    val recentHistory: StateFlow<List<HistoryEntity>> = _recentHistory.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<BookmarkEntity>>(emptyList())
    val bookmarks: StateFlow<List<BookmarkEntity>> = _bookmarks.asStateFlow()

    private val _desktopSite = MutableStateFlow(false)
    val desktopSite: StateFlow<Boolean> = _desktopSite.asStateFlow()

    val agent: AgentLoop = AgentLoop(
        engine = engine,
        browser = browser,
        onMessage = { msg -> _messages.value = _messages.value + msg },
        onActionResult = { }
    )

    init {
        SharedPrefsHolder.init(app)
        browser.onStateChanged = { _revision.value = _revision.value + 1 }
        // Chrome starts on a single tab showing the home page.
        browser.newTab()
        refreshHistory()
        refreshBookmarks()
    }

    // ----------------------------------------------------------------
    // Tabs
    // ----------------------------------------------------------------

    val tabs: List<BrowserTab> get() = browser.tabList
    val activeTab: BrowserTab? get() = browser.active

    fun newTab(incognito: Boolean = false) {
        browser.newTab(incognito = incognito)
        closeOverlays()
    }

    fun selectTab(tab: BrowserTab) {
        browser.activate(tab)
        _showTabSwitcher.value = false
    }

    fun closeTab(tab: BrowserTab) {
        browser.closeTab(tab)
        if (browser.tabList.isEmpty()) {
            browser.newTab()
        }
    }

    fun closeAllTabs() {
        browser.closeAllTabs()
        browser.newTab()
        closeOverlays()
    }

    // ----------------------------------------------------------------
    // Navigation
    // ----------------------------------------------------------------

    fun loadUrl(input: String) {
        browser.load(input)
    }

    fun goHome() {
        browser.goHome()
    }

    fun reload() = browser.reload()
    fun stopLoading() = browser.stopLoading()
    fun goBack(): Boolean = browser.goBack()
    fun goForward(): Boolean = browser.goForward()
    fun canGoBack(): Boolean = browser.canGoBack()
    fun canGoForward(): Boolean = browser.canGoForward()

    fun onPageFinished(tab: BrowserTab, url: String, title: String) {
        if (!tab.isIncognito && url.isNotBlank() && !url.startsWith("about:") &&
            !url.startsWith("chrome://")
        ) {
            viewModelScope.launch {
                dao.addHistory(
                    HistoryEntity(
                        url = url,
                        title = title.ifBlank { url },
                        visitedAt = System.currentTimeMillis()
                    )
                )
                refreshHistory()
            }
        }
    }

    // ----------------------------------------------------------------
    // Chrome menu actions
    // ----------------------------------------------------------------

    fun openMenu() { _showMenu.value = true }
    fun closeMenu() { _showMenu.value = false }

    fun openTabSwitcher() {
        _showMenu.value = false
        _showTabSwitcher.value = true
    }

    fun closeTabSwitcher() { _showTabSwitcher.value = false }

    fun openHistory() {
        _showMenu.value = false
        refreshHistory()
        _showHistory.value = true
    }

    fun closeHistory() { _showHistory.value = false }

    fun openBookmarks() {
        _showMenu.value = false
        refreshBookmarks()
        _showBookmarks.value = true
    }

    fun closeBookmarks() { _showBookmarks.value = false }

    fun toggleDesktopSite() {
        val next = !_desktopSite.value
        _desktopSite.value = next
        browser.setDesktopSite(next)
    }

    fun openSettings() { _showMenu.value = false; _showSettings.value = true }
    fun closeSettings() { _showSettings.value = false }

    fun closeOverlays() {
        _showMenu.value = false
        _showTabSwitcher.value = false
        _showHistory.value = false
        _showBookmarks.value = false
        _showChat.value = false
        _showSettings.value = false
    }

    fun clearBrowsingData() {
        browser.clearBrowsingData()
        viewModelScope.launch {
            dao.clearHistory()
            refreshHistory()
        }
    }

    // ----------------------------------------------------------------
    // AI assistant
    // ----------------------------------------------------------------

    fun openChat() { _showMenu.value = false; _showChat.value = true }
    fun toggleChat() { _showChat.value = !_showChat.value }
    fun sendMessage(text: String) { agent.run(text) }
    fun approveAction(action: AiAction) = agent.approve(action)
    fun denyAction(action: AiAction) = agent.deny(action)
    fun stopAgent() = agent.stop()

    // ----------------------------------------------------------------
    // Bookmarks & history
    // ----------------------------------------------------------------

    fun isBookmarked(url: String): Boolean =
        _bookmarks.value.any { it.url == url }

    fun toggleBookmark(url: String, title: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            val existing = dao.getBookmarkByUrl(url)
            if (existing == null) {
                dao.addBookmark(
                    BookmarkEntity(
                        url = url,
                        title = title.ifBlank { url },
                        createdAt = System.currentTimeMillis()
                    )
                )
            } else {
                dao.deleteBookmarkByUrl(url)
            }
            refreshBookmarks()
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            dao.deleteBookmarkByUrl(bookmark.url)
            refreshBookmarks()
        }
    }

    fun deleteHistoryItem(item: HistoryEntity) {
        viewModelScope.launch {
            dao.deleteHistoryByUrl(item.url)
            refreshHistory()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            dao.clearHistory()
            refreshHistory()
        }
    }

    private fun refreshHistory() {
        viewModelScope.launch { _recentHistory.value = dao.getRecentHistory(200) }
    }

    private fun refreshBookmarks() {
        viewModelScope.launch { _bookmarks.value = dao.getAllBookmarks() }
    }

    // ----------------------------------------------------------------
    // Back button, Chrome order: overlay → history → tab → exit
    // ----------------------------------------------------------------

    /** @return true when the back press was consumed. */
    fun handleBack(): Boolean {
        if (_showSettings.value) { _showSettings.value = false; return true }
        if (_showBookmarks.value) { _showBookmarks.value = false; return true }
        if (_showHistory.value) { _showHistory.value = false; return true }
        if (_showMenu.value) { _showMenu.value = false; return true }
        if (_showTabSwitcher.value) {
            _showTabSwitcher.value = false
            if (browser.tabList.isEmpty()) browser.newTab()
            return true
        }
        if (_showChat.value) { _showChat.value = false; return true }
        if (browser.canGoBack()) return browser.goBack()
        val tab = browser.active
        if (tab != null && !tab.showNtp) {
            browser.goHome()
            return true
        }
        if (browser.tabList.size > 1) {
            browser.active?.let { browser.closeTab(it) }
            return true
        }
        return false
    }

    override fun onCleared() {
        super.onCleared()
        agent.stop()
        browser.dispose()
    }
}
