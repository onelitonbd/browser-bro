package com.browserbro.app.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Message
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** Default url used by the omnibox / new tab page. */
const val HOME_URL = "https://www.google.com"

/** Desktop Chrome user agent used when "Desktop site" is enabled. */
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/124.0.0.0 Safari/537.36"

/** A single browser tab. Holds its own WebView so tab state survives switching. */
class BrowserTab(
    val id: String,
    var url: String = "",
    var title: String = "",
    var isIncognito: Boolean = false,
    /** True while the Chrome-style new tab page should cover the web content. */
    var showNtp: Boolean = true
) {
    var webView: WebView? = null
    var isLoading: Boolean = false
    var progress: Int = 0
}

/**
 * Owns every tab (each with its own WebView) and executes AI actions against
 * the active tab. Exposes suspend helpers so the agent loop can drive the page
 * from a coroutine.
 */
class BrowserController(context: Context) {

    private val appContext = context.applicationContext
    private val tabs = mutableListOf<BrowserTab>()
    private var activeTab: BrowserTab? = null
    private var nextTabId = 0

    // Maps a snapshot ref id -> a short description of the element.
    private val elementDescriptions = mutableMapOf<String, String>()

    /** Called whenever a tab changes state so the UI can re-render. */
    var onStateChanged: (() -> Unit)? = null

    /** When true all tabs request desktop versions of pages. */
    var desktopSite: Boolean = false
        private set

    val tabList: List<BrowserTab> get() = tabs.toList()
    val active: BrowserTab? get() = activeTab

    /** Create a new tab and make it active. */
    fun newTab(url: String = "", incognito: Boolean = false): BrowserTab {
        val tab = BrowserTab(
            id = "tab_${nextTabId++}",
            url = url,
            isIncognito = incognito,
            showNtp = url.isBlank()
        )
        tab.webView = createWebView(tab)
        tabs.add(tab)
        activate(tab)
        if (url.isNotBlank()) {
            tab.webView?.loadUrl(url)
        }
        notifyChanged()
        return tab
    }

    fun activate(tab: BrowserTab) {
        activeTab = tab
        notifyChanged()
    }

    fun closeTab(tab: BrowserTab) {
        tab.webView?.stopLoading()
        tab.webView?.loadUrl("about:blank")
        tab.webView?.destroy()
        tab.webView = null
        tabs.remove(tab)
        if (activeTab == tab) {
            activeTab = tabs.firstOrNull()
        }
        notifyChanged()
    }

    fun closeAllTabs() {
        tabs.forEach { tab ->
            tab.webView?.stopLoading()
            tab.webView?.loadUrl("about:blank")
            tab.webView?.destroy()
            tab.webView = null
        }
        tabs.clear()
        activeTab = null
        notifyChanged()
    }

    /** Toggle desktop / mobile rendering for every open tab. */
    fun setDesktopSite(enabled: Boolean) {
        desktopSite = enabled
        tabs.forEach { tab ->
            applyUserAgent(tab.webView?.settings)
            tab.webView?.reload()
        }
        notifyChanged()
    }

    // -----------------------------------------------------------------
    // WebView setup
    // -----------------------------------------------------------------

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(tab: BrowserTab): WebView {
        val webView = WebView(appContext)
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.mediaPlaybackRequiresUserGesture = false
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.setSupportMultipleWindows(true)
        applyUserAgent(settings)

        webView.setBackgroundColor(0xFF202124.toInt())

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                tab.isLoading = true
                tab.showNtp = false
                if (!url.isNullOrBlank()) tab.url = url
                notifyChanged()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                tab.isLoading = false
                tab.progress = 100
                if (!url.isNullOrBlank()) tab.url = url
                tab.title = view?.title ?: ""
                notifyChanged()
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme == "http" || scheme == "https" || scheme == "about" ||
                    scheme == "file" || scheme == "data" || scheme == "blob"
                ) {
                    return false
                }
                // Hand non-web schemes (mailto:, intent:, market:, tel:, ...) to the OS.
                return try {
                    val intent = Intent(Intent.ACTION_VIEW, uri)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    appContext.startActivity(intent)
                    true
                } catch (e: Exception) {
                    true
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                tab.progress = newProgress
                tab.isLoading = newProgress < 100
                if (newProgress >= 100) tab.title = view?.title ?: tab.title
                notifyChanged()
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                // target=_blank / window.open → open a real background-style tab.
                val newTab = newTab()
                newTab.showNtp = false
                transport.webView = newTab.webView
                resultMsg.sendToTarget()
                return true
            }
        }

        webView.addJavascriptInterface(SnapshotBridge(this), "BbBroBridge")
        return webView
    }

    private fun applyUserAgent(settings: WebSettings?) {
        settings ?: return
        settings.userAgentString = if (desktopSite) {
            DESKTOP_USER_AGENT
        } else {
            WebSettings.getDefaultUserAgent(appContext)
        }
    }

    private fun notifyChanged() {
        onStateChanged?.invoke()
    }

    // -----------------------------------------------------------------
    // Navigation helpers used by the UI
    // -----------------------------------------------------------------

    /** Turn whatever the user typed into a URL (or a Google search). */
    fun resolveInput(input: String): String {
        val s = input.trim()
        if (s.isEmpty()) return HOME_URL
        if (s.startsWith("http://") || s.startsWith("https://") ||
            s.startsWith("file://") || s.startsWith("about:")
        ) return s
        if (s.contains(".") && !s.contains(" ")) return "https://$s"
        return "https://www.google.com/search?q=" +
            java.net.URLEncoder.encode(s, "UTF-8")
    }

    /** Load [input] in the active tab (creating one if needed). */
    fun load(input: String): BrowserTab {
        val url = resolveInput(input)
        val tab = activeTab ?: newTab()
        tab.url = url
        tab.showNtp = false
        tab.webView?.loadUrl(url)
        notifyChanged()
        return tab
    }

    /** Return the active tab to the Chrome-style new tab page. */
    fun goHome() {
        val tab = activeTab ?: newTab()
        tab.url = ""
        tab.title = ""
        tab.showNtp = true
        tab.isLoading = false
        tab.webView?.loadUrl("about:blank")
        notifyChanged()
    }

    fun reload() {
        activeTab?.webView?.reload()
        notifyChanged()
    }

    fun stopLoading() {
        activeTab?.webView?.stopLoading()
        activeTab?.isLoading = false
        notifyChanged()
    }

    fun canGoBack(): Boolean = activeTab?.webView?.canGoBack() == true
    fun canGoForward(): Boolean = activeTab?.webView?.canGoForward() == true

    fun goBack(): Boolean {
        val wv = activeTab?.webView ?: return false
        return if (wv.canGoBack()) {
            wv.goBack(); notifyChanged(); true
        } else false
    }

    fun goForward(): Boolean {
        val wv = activeTab?.webView ?: return false
        return if (wv.canGoForward()) {
            wv.goForward(); notifyChanged(); true
        } else false
    }

    /** Wipe cookies, cache and HTML5 storage (used by "Clear browsing data"). */
    fun clearBrowsingData() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        tabs.forEach { tab ->
            tab.webView?.clearCache(true)
            tab.webView?.clearHistory()
            tab.webView?.clearFormData()
        }
        notifyChanged()
    }

    // -----------------------------------------------------------------
    // Action execution (called by the AI agent loop)
    // -----------------------------------------------------------------

    /** Navigate the active tab to a URL. */
    suspend fun navigate(url: String): ActionOutcome {
        val tab = activeTab ?: return ActionOutcome(false, "No active tab.")
        return withContext(Dispatchers.Main) {
            try {
                val resolved = resolveInput(url)
                tab.webView?.loadUrl(resolved)
                tab.url = resolved
                tab.showNtp = false
                ActionOutcome(true, "Navigated to $resolved")
            } catch (e: Exception) {
                ActionOutcome(false, e.message ?: "Navigation failed")
            }
        }
    }

    suspend fun goBackAction(): ActionOutcome = withContext(Dispatchers.Main) {
        if (goBack()) ActionOutcome(true, "Went back") else ActionOutcome(false, "Cannot go back")
    }

    suspend fun goForwardAction(): ActionOutcome = withContext(Dispatchers.Main) {
        if (goForward()) ActionOutcome(true, "Went forward") else ActionOutcome(false, "Cannot go forward")
    }

    /** Scroll the active page up or down. */
    suspend fun scroll(direction: String): ActionOutcome = withContext(Dispatchers.Main) {
        val webView = activeTab?.webView ?: return@withContext ActionOutcome(false, "No active tab.")
        val js = if (direction == "up") {
            "window.scrollBy(0, -window.innerHeight);"
        } else {
            "window.scrollBy(0, window.innerHeight);"
        }
        val result = evaluateJs(webView, js)
        ActionOutcome(result != null, result ?: "Scrolled")
    }

    /** Click an element by its snapshot ref id. */
    suspend fun click(ref: String): ActionOutcome = withContext(Dispatchers.Main) {
        val webView = activeTab?.webView ?: return@withContext ActionOutcome(false, "No active tab.")
        val js = """
            (function() {
                var el = document.querySelector('[data-bbref="$ref"]');
                if (el) { el.scrollIntoView({block:'center'}); el.click(); return 'clicked'; }
                return 'not found';
            })();
        """.trimIndent()
        val result = evaluateJs(webView, js)
        ActionOutcome(result == "clicked", result ?: "Click failed")
    }

    /** Type text into an element by its snapshot ref id. */
    suspend fun type(ref: String, text: String): ActionOutcome = withContext(Dispatchers.Main) {
        val webView = activeTab?.webView ?: return@withContext ActionOutcome(false, "No active tab.")
        val escaped = text.replace("\\", "\\\\").replace("'", "\\'")
        val js = """
            (function() {
                var el = document.querySelector('[data-bbref="$ref"]');
                if (!el) return 'not found';
                el.focus();
                el.value = '$escaped';
                el.dispatchEvent(new Event('input', {bubbles:true}));
                el.dispatchEvent(new Event('change', {bubbles:true}));
                return 'typed';
            })();
        """.trimIndent()
        val result = evaluateJs(webView, js)
        ActionOutcome(result == "typed", result ?: "Type failed")
    }

    /** Wait briefly for a condition (best-effort: just a short delay). */
    suspend fun wait(condition: String): ActionOutcome {
        kotlinx.coroutines.delay(1500)
        return ActionOutcome(true, "Waited for: $condition")
    }

    /**
     * Get a compact snapshot of the current page: interactable elements with
     * stable ref ids. This is what the AI sees instead of the full DOM.
     */
    suspend fun getSnapshot(): ActionOutcome = withContext(Dispatchers.Main) {
        val webView = activeTab?.webView ?: return@withContext ActionOutcome(false, "No active tab.")
        elementDescriptions.clear()
        val js = """
            (function() {
                document.querySelectorAll('[data-bbref]').forEach(function(el){ el.removeAttribute('data-bbref'); });
                var sel = 'a,button,input,textarea,select,[onclick],[role=button],[role=link]';
                var els = document.querySelectorAll(sel);
                var refs = [];
                var counter = 0;
                els.forEach(function(el){
                    if (counter >= 60) return;
                    var r = el.getBoundingClientRect();
                    if (r.width < 1 || r.height < 1) return;
                    var ref = 'e' + counter++;
                    el.setAttribute('data-bbref', ref);
                    var label = (el.getAttribute('aria-label') || el.textContent || el.getAttribute('placeholder') || el.getAttribute('name') || el.id || el.tagName || '').trim().substring(0, 40);
                    refs.push(ref + ' | ' + el.tagName.toLowerCase() + ' | ' + label);
                });
                return refs.join('\n');
            })();
        """.trimIndent()
        val result = evaluateJs(webView, js)
        if (result != null) ActionOutcome(true, result) else ActionOutcome(false, "Snapshot failed")
    }

    /** Get readable text content of the current page. */
    suspend fun getPageText(): ActionOutcome = withContext(Dispatchers.Main) {
        val webView = activeTab?.webView ?: return@withContext ActionOutcome(false, "No active tab.")
        val js = """
            (function() {
                var body = document.body;
                if (!body) return '';
                return (body.innerText || body.textContent || '').trim().substring(0, 4000);
            })();
        """.trimIndent()
        val result = evaluateJs(webView, js)
        if (result != null) ActionOutcome(true, result) else ActionOutcome(false, "Get text failed")
    }

    private suspend fun evaluateJs(webView: WebView, js: String): String? =
        suspendCancellableCoroutine { cont ->
            webView.post {
                webView.evaluateJavascript(js) { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }
        }

    fun setElementDescription(ref: String, description: String) {
        elementDescriptions[ref] = description
    }

    fun lookupDescription(ref: String): String = elementDescriptions[ref] ?: ref

    /**
     * Called when the hosting Activity goes away (rotation, background, finish).
     *
     * The tab list and the ViewModel survive configuration changes, so the
     * WebViews must NOT be destroyed here — only detached from the dying view
     * hierarchy. On a real process death everything is released anyway.
     */
    fun detachAll() {
        tabs.forEach { tab ->
            val wv = tab.webView ?: return@forEach
            (wv.parent as? android.view.ViewGroup)?.removeView(wv)
        }
    }

    /** Release everything (real teardown only). */
    fun dispose() {
        closeAllTabs()
        onStateChanged = null
    }
}

data class ActionOutcome(val success: Boolean, val output: String)

/**
 * JavaScript bridge. Injects snapshot refs and exposes helpers to the page.
 * This is the counterpart to the JS injected in [BrowserController].
 */
class SnapshotBridge(private val controller: BrowserController) {
    @JavascriptInterface
    fun getRefs(): String = ""
}
