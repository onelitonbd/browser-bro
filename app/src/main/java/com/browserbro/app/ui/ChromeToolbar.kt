package com.browserbro.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.browserbro.app.browser.BrowserTab
import kotlin.math.min

/**
 * Chrome's top toolbar, pixel-for-pixel:
 *   [ home ]  [ omnibox ............... ]  [ + ]  [ ▢n ]  [ ⋮ ]
 */
@Composable
fun ChromeToolbar(
    tab: BrowserTab?,
    tabCount: Int,
    onHome: () -> Unit,
    onOpenOmnibox: () -> Unit,
    onNewTab: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(ChromeColors.Surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onHome, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Filled.Home,
                    contentDescription = "Home",
                    tint = ChromeColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            OmniboxPill(
                url = tab?.url ?: "",
                isLoading = tab?.isLoading == true,
                onClick = onOpenOmnibox,
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = onNewTab, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "New tab",
                    tint = ChromeColors.TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            TabCountButtonLive(count = tabCount, onClick = onOpenTabs)

            IconButton(onClick = onOpenMenu, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = "Menu",
                    tint = ChromeColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (tab?.isLoading == true) {
            LinearProgressIndicator(
                progress = { (tab.progress.coerceIn(0, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = ChromeColors.Accent,
                trackColor = Color.Transparent
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

/** The rounded URL pill. Tapping it opens the omnibox edit surface. */
@Composable
private fun OmniboxPill(
    url: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val host = hostOf(url)
    val isSearch = url.contains("google.com/search")
    Row(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(ChromeColors.Omnibox)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (url.isBlank()) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = ChromeColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Search Google or type URL",
                color = ChromeColors.TextSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            if (!isSearch && url.startsWith("https")) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = "Secure connection",
                    tint = ChromeColors.TextSecondary,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = host.ifBlank { url },
                color = ChromeColors.TextPrimary,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/** Chrome's tab-count button but with the live tab count. */
@Composable
fun TabCountButtonLive(count: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 19.dp, height = 19.dp)
                .border(1.6.dp, ChromeColors.TextPrimary, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (count > 99) ":D" else count.toString(),
                color = ChromeColors.TextPrimary,
                fontSize = if (count > 9) 9.sp else 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/** Thin divider used under the toolbar. */
@Composable
fun ChromeDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(ChromeColors.Divider)
    )
}

/** Small progress arc placeholder for thumbnails. */
@Composable
fun CircleProgress(fraction: Float, size: Int = 18, color: Color = ChromeColors.Accent) {
    Canvas(modifier = Modifier.size(size.dp)) {
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * min(1f, fraction),
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
    }
}

/** Extracts "google.com" from "https://www.google.com/search?q=x". */
fun hostOf(url: String): String {
    if (url.isBlank()) return ""
    return try {
        val uri = java.net.URI(url)
        val host = uri.host ?: return url.take(30)
        host.removePrefix("www.")
    } catch (e: Exception) {
        url.removePrefix("https://").removePrefix("http://").substringBefore("/").take(30)
    }
}

/** Full URL without scheme, for the omnibox edit field. */
fun displayUrl(url: String): String = url
    .removePrefix("https://")
    .removePrefix("http://")
    .let { if (it.endsWith("/") && it.count { c -> c == '/' } == 1) it.dropLast(1) else it }
