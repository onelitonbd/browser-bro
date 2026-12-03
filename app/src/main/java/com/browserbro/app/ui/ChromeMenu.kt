package com.browserbro.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Chrome's three-dot overflow menu. Rendered as a dark sheet from the bottom,
 * which is how Chrome presents it on phones in dark theme.
 */
@Composable
fun ChromeOverflowMenu(
    isBookmarked: Boolean,
    desktopSite: Boolean,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onHistory: () -> Unit,
    onBookmarks: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onReload: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onClearData: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAssistant: () -> Unit
) {
    Scrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ChromeColors.Surface)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp)
        ) {
            MenuRow(Icons.Filled.Add, "New tab", onNewTab)
            MenuRow(Icons.Filled.OpenInNew, "New Incognito tab", onNewIncognitoTab)
            MenuRow(Icons.Filled.History, "History", onHistory)
            MenuRow(Icons.Filled.Bookmark, "Bookmarks", onBookmarks)
            MenuRow(
                if (isBookmarked) Icons.Filled.Star else Icons.Filled.Bookmark,
                if (isBookmarked) "Edit bookmark" else "Bookmark this page",
                onToggleBookmark
            )
            MenuRow(Icons.Filled.Share, "Share…", onShare)
            MenuRow(Icons.Filled.Refresh, "Reload", onReload)
            MenuRow(
                icon = Icons.Filled.MoreVert,
                title = "Desktop site",
                onClick = onToggleDesktopSite,
                trailing = {
                    Switch(
                        checked = desktopSite,
                        onCheckedChange = { onToggleDesktopSite() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ChromeColors.Surface,
                            checkedTrackColor = ChromeColors.Accent,
                            uncheckedThumbColor = ChromeColors.TextSecondary,
                            uncheckedTrackColor = Color(0xFF5F6368)
                        ),
                        modifier = Modifier.size(width = 40.dp, height = 24.dp)
                    )
                }
            )
            MenuRow(Icons.Filled.Delete, "Clear browsing data", onClearData)
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(0.6.dp)
                    .background(ChromeColors.Divider)
            )
            MenuRow(Icons.Filled.Settings, "Settings", onOpenSettings)
            MenuRow(Icons.Filled.MoreVert, "Ask Browser Bro (AI)", onOpenAssistant)
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = ChromeColors.TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            title,
            color = ChromeColors.TextPrimary,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

/** Full-screen translucent scrim that dismisses on tap, with content at bottom. */
@Composable
fun Scrim(
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.BottomCenter,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = alignment
    ) {
        Box(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* swallow taps so they don't dismiss the menu */ }
        ) {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                content()
            }
        }
    }
}
