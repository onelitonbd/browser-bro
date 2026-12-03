package com.browserbro.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.browserbro.app.BrowserViewModel
import com.browserbro.app.WebContentView

/**
 * Root of the Chrome-style browser surface.
 *
 * Layout, top to bottom:
 *   status bar → toolbar (home / omnibox / new tab / tab count / menu)
 *   → web content or the New Tab Page
 * with full-screen overlays for the tab switcher, omnibox editing, menu,
 * history, bookmarks, and the AI assistant.
 */
@Composable
fun BrowserScreen(viewModel: BrowserViewModel) {
    // Reading the revision in this composable's body is what recomposes the
    // toolbar / content whenever a tab mutates (url, title, progress, list).
    val revision by viewModel.revision.collectAsState()

    val messages by viewModel.messages.collectAsState()
    val showChat by viewModel.showChat.collectAsState()
    val showSettings by viewModel.showSettings.collectAsState()
    val showMenu by viewModel.showMenu.collectAsState()
    val showTabs by viewModel.showTabSwitcher.collectAsState()
    val showHistory by viewModel.showHistory.collectAsState()
    val showBookmarks by viewModel.showBookmarks.collectAsState()
    val history by viewModel.recentHistory.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val desktopSite by viewModel.desktopSite.collectAsState()
    val pendingAction by viewModel.agent.pendingAction.collectAsState()

    var omniboxOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val tabs = viewModel.tabs
    val active = viewModel.activeTab
    // `revision` is read above so a tab mutation recomposes this screen. The
    // size of the tiny marker is tied to it, which keeps the read non-const.
    val revisionMarkerModifier = Modifier.size((revision % 1).dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChromeColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = revisionMarkerModifier)
            ChromeToolbar(
                tab = active,
                tabCount = tabs.size,
                onHome = { viewModel.goHome() },
                onOpenOmnibox = { omniboxOpen = true },
                onNewTab = { viewModel.newTab() },
                onOpenTabs = { viewModel.openTabSwitcher() },
                onOpenMenu = { viewModel.openMenu() }
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (active == null) {
                    NewTabPage(
                        history = history,
                        onOpenOmnibox = { omniboxOpen = true },
                        onNavigate = { viewModel.loadUrl(it) },
                        onOpenDiscoverMenu = { viewModel.openMenu() },
                        onOpenSettings = { viewModel.openSettings() }
                    )
                } else if (active.showNtp) {
                    NewTabPage(
                        history = history,
                        onOpenOmnibox = { omniboxOpen = true },
                        onNavigate = { viewModel.loadUrl(it) },
                        onOpenDiscoverMenu = { viewModel.openMenu() },
                        onOpenSettings = { viewModel.openSettings() }
                    )
                } else {
                    WebContentView(
                        tab = active,
                        onPageFinished = { tab, url, title ->
                            viewModel.onPageFinished(tab, url, title)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // ---------------- overlays ----------------

        if (omniboxOpen) {
            OmniboxSheet(
                initialUrl = active?.url ?: "",
                history = history,
                bookmarks = bookmarks,
                onNavigate = { input ->
                    omniboxOpen = false
                    viewModel.loadUrl(input)
                },
                onDismiss = { omniboxOpen = false }
            )
        }

        if (showTabs) {
            TabSwitcher(
                tabs = tabs,
                activeTabId = active?.id,
                onSelect = { viewModel.selectTab(it) },
                onClose = { viewModel.closeTab(it) },
                onNewTab = { viewModel.newTab() },
                onOpenMenu = { viewModel.openMenu() }
            )
        }

        if (showHistory) {
            HistoryScreen(
                history = history,
                onOpen = { url -> viewModel.closeHistory(); viewModel.loadUrl(url) },
                onDelete = { viewModel.deleteHistoryItem(it) },
                onClearAll = { confirmClear = true },
                onBack = { viewModel.closeHistory() }
            )
        }

        if (showBookmarks) {
            BookmarksScreen(
                bookmarks = bookmarks,
                onOpen = { url -> viewModel.closeBookmarks(); viewModel.loadUrl(url) },
                onDelete = { viewModel.deleteBookmark(it) },
                onBack = { viewModel.closeBookmarks() }
            )
        }

        if (showMenu) {
            ChromeOverflowMenu(
                isBookmarked = viewModel.isBookmarked(active?.url ?: ""),
                desktopSite = desktopSite,
                onDismiss = { viewModel.closeMenu() },
                onNewTab = { viewModel.closeMenu(); viewModel.newTab() },
                onNewIncognitoTab = { viewModel.closeMenu(); viewModel.newTab(incognito = true) },
                onHistory = { viewModel.openHistory() },
                onBookmarks = { viewModel.openBookmarks() },
                onToggleBookmark = {
                    viewModel.closeMenu()
                    viewModel.toggleBookmark(active?.url ?: "", active?.title ?: "")
                },
                onShare = {
                    viewModel.closeMenu()
                    val url = active?.url.orEmpty()
                    if (url.isNotBlank()) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, url)
                        }
                        context.startActivity(Intent.createChooser(send, "Share link"))
                    }
                },
                onReload = { viewModel.closeMenu(); viewModel.reload() },
                onToggleDesktopSite = { viewModel.toggleDesktopSite() },
                onClearData = { viewModel.closeMenu(); confirmClear = true },
                onOpenSettings = { viewModel.openSettings() },
                onOpenAssistant = { viewModel.openChat() }
            )
        }

        if (showChat) {
            ChatPanel(
                messages = messages,
                onSend = { viewModel.sendMessage(it) },
                onStop = { viewModel.stopAgent() },
                onClose = { viewModel.toggleChat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .align(Alignment.BottomCenter)
            )
        }

        pendingAction?.let { action ->
            PermissionDialog(
                action = action,
                onApprove = { viewModel.approveAction(action) },
                onDeny = { viewModel.denyAction(action) }
            )
        }

        if (showSettings) {
            SettingsDialog(viewModel = viewModel, onDismiss = { viewModel.closeSettings() })
        }

        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                containerColor = ChromeColors.Surface,
                title = { Text("Clear browsing data?", color = ChromeColors.TextPrimary) },
                text = {
                    Text(
                        "Cookies, cached files and browsing history will be removed.",
                        color = ChromeColors.TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmClear = false
                        viewModel.clearBrowsingData()
                    }) { Text("Clear", color = ChromeColors.Accent) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) {
                        Text("Cancel", color = ChromeColors.TextSecondary)
                    }
                }
            )
        }
    }
}

