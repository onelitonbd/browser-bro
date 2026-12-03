package com.browserbro.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.browserbro.app.data.BookmarkEntity
import com.browserbro.app.data.HistoryEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<HistoryEntity>,
    onOpen: (String) -> Unit,
    onDelete: (HistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    LibraryScaffold(
        title = "History",
        onBack = onBack,
        action = {
            IconButton(onClick = onClearAll) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Clear history",
                    tint = ChromeColors.TextPrimary
                )
            }
        }
    ) {
        if (history.isEmpty()) {
            EmptyState("Nothing here yet", "Pages you visit will show up here.")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(history, key = { it.id }) { item ->
                    LibraryRow(
                        icon = Icons.Filled.History,
                        title = item.title.ifBlank { hostOf(item.url) },
                        subtitle = hostOf(item.url),
                        trailingLabel = timeLabel(item.visitedAt),
                        onClick = { onOpen(item.url) },
                        onDismiss = { onDelete(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    onOpen: (String) -> Unit,
    onDelete: (BookmarkEntity) -> Unit,
    onBack: () -> Unit
) {
    LibraryScaffold(title = "Bookmarks", onBack = onBack) {
        if (bookmarks.isEmpty()) {
            EmptyState("No bookmarks", "Tap ⋮ → Bookmark this page to save a page here.")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(bookmarks, key = { it.id }) { item ->
                    LibraryRow(
                        icon = Icons.Filled.Star,
                        title = item.title.ifBlank { hostOf(item.url) },
                        subtitle = hostOf(item.url),
                        trailingLabel = null,
                        onClick = { onOpen(item.url) },
                        onDismiss = { onDelete(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryScaffold(
    title: String,
    onBack: () -> Unit,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChromeColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ChromeColors.TextPrimary
                )
            }
            Text(
                title,
                color = ChromeColors.TextPrimary,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f)
            )
            action?.invoke()
        }
        ChromeDivider()
        content()
    }
}

@Composable
private fun LibraryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    trailingLabel: String?,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = ChromeColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = ChromeColors.TextPrimary,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = ChromeColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingLabel != null) {
            Text(trailingLabel, color = ChromeColors.TextSecondary, fontSize = 11.5.sp)
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Cancel,
                contentDescription = "Remove",
                tint = ChromeColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp)
            .height(0.6.dp)
            .background(ChromeColors.Divider.copy(alpha = 0.6f))
    )
}

@Composable
private fun EmptyState(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = ChromeColors.TextPrimary, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(body, color = ChromeColors.TextSecondary, fontSize = 13.sp)
    }
}

private fun timeLabel(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
