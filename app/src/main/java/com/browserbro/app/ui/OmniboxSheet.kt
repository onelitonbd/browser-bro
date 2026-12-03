package com.browserbro.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.browserbro.app.data.BookmarkEntity
import com.browserbro.app.data.HistoryEntity

/**
 * Chrome's omnibox in its "editing" state: a full-screen dark surface with the
 * URL in the pill, autofocus + keyboard, and suggestions underneath
 * (bookmarks first, then history matches).
 */
@Composable
fun OmniboxSheet(
    initialUrl: String,
    history: List<HistoryEntity>,
    bookmarks: List<BookmarkEntity>,
    onNavigate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var field by remember {
        // Chrome selects everything so typing replaces the URL.
        mutableStateOf(
            TextFieldValue(
                text = displayUrl(initialUrl),
                selection = TextRange(0, displayUrl(initialUrl).length)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val query = field.text.trim()

    val suggestions = remember(query, history, bookmarks) {
        buildSuggestions(query, history, bookmarks)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChromeColors.Background)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // ---- omnibox edit row ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close",
                        tint = ChromeColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(ChromeColors.OmniboxFocused)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        tint = ChromeColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (field.text.isEmpty()) {
                            Text(
                                "Search Google or type URL",
                                color = ChromeColors.TextSecondary,
                                fontSize = 15.sp
                            )
                        }
                        BasicTextField(
                            value = field,
                            onValueChange = { field = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            singleLine = true,
                            textStyle = TextStyle(
                                color = ChromeColors.TextPrimary,
                                fontSize = 15.sp
                            ),
                            cursorBrush = SolidColor(ChromeColors.Accent),
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Go,
                                keyboardType = KeyboardType.Uri
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    if (query.isNotEmpty()) onNavigate(query) else onDismiss()
                                }
                            )
                        )
                    }
                    if (field.text.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { field = TextFieldValue("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Cancel,
                                contentDescription = "Clear",
                                tint = ChromeColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { if (query.isNotEmpty()) onNavigate(query) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Go", color = ChromeColors.Accent, fontSize = 15.sp)
                }
            }

            ChromeDivider()

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(suggestions, key = { it.key }) { s ->
                    SuggestionRow(s) { onNavigate(s.target) }
                }
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }
        }
    }
}

private data class Suggestion(
    val key: String,
    val primary: String,
    val secondary: String?,
    val target: String,
    val isBookmark: Boolean,
    val isSearch: Boolean
)

private fun buildSuggestions(
    query: String,
    history: List<HistoryEntity>,
    bookmarks: List<BookmarkEntity>
): List<Suggestion> {
    val out = mutableListOf<Suggestion>()

    if (query.isNotEmpty()) {
        out += Suggestion(
            key = "search:$query",
            primary = query,
            secondary = "Google Search",
            target = query,
            isBookmark = false,
            isSearch = true
        )
        if (query.contains(".") && !query.contains(" ")) {
            out += Suggestion(
                key = "goto:$query",
                primary = query,
                secondary = "Go to site",
                target = if (query.startsWith("http")) query else "https://$query",
                isBookmark = false,
                isSearch = false
            )
        }
    }

    val filteredBookmarks = if (query.isEmpty()) bookmarks else bookmarks.filter {
        it.title.contains(query, true) || it.url.contains(query, true)
    }
    filteredBookmarks.take(4).forEach { b ->
        out += Suggestion(
            key = "bm:${b.url}",
            primary = b.title.ifBlank { hostOf(b.url) },
            secondary = hostOf(b.url),
            target = b.url,
            isBookmark = true,
            isSearch = false
        )
    }

    val filteredHistory = if (query.isEmpty()) history else history.filter {
        it.title.contains(query, true) || it.url.contains(query, true)
    }
    filteredHistory.take(8).forEach { h ->
        out += Suggestion(
            key = "h:${h.url}",
            primary = h.title.ifBlank { hostOf(h.url) },
            secondary = hostOf(h.url),
            target = h.url,
            isBookmark = false,
            isSearch = false
        )
    }

    return out.distinctBy { it.key }
}

@Composable
private fun SuggestionRow(s: Suggestion, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                when {
                    s.isSearch -> Icons.Filled.Search
                    s.isBookmark -> Icons.Filled.Star
                    else -> Icons.Filled.History
                },
                contentDescription = null,
                tint = ChromeColors.TextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                s.primary,
                color = ChromeColors.TextPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (s.secondary != null) {
                Text(
                    s.secondary,
                    color = ChromeColors.TextSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
