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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.browserbro.app.data.HistoryEntity

/**
 * Chrome for Android's New Tab Page (dark theme), matching the reference
 * screenshot: Google wordmark, search pill, "Google offered in", trending
 * searches list, and a footer with Dark theme / Settings / Privacy / Terms.
 */
@Composable
fun NewTabPage(
    history: List<HistoryEntity>,
    onOpenOmnibox: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenDiscoverMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Real Chrome mixes your recent history into Discover; we show a handful of
    // "trending" style rows seeded by history so the page is never empty.
    val trending = trendingQueries(history)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ChromeColors.NewTabBg)
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(56.dp))
                    GoogleWordmark(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(28.dp))
                    NtpSearchPill(onClick = onOpenOmnibox)
                    Spacer(modifier = Modifier.height(22.dp))
                    GoogleOfferedIn(onBangla = { onNavigate("https://www.google.com/webhp?hl=bn") })
                    Spacer(modifier = Modifier.height(34.dp))
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Trending searches",
                        color = ChromeColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Normal
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenDiscoverMenu),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "Discover options",
                            tint = ChromeColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            items(trending) { item ->
                TrendingRow(
                    title = item.first,
                    subtitle = item.second,
                    onClick = { onNavigate(item.third) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(ChromeColors.Divider)
                )
                NtpFooter(
                    onOpenSettings = onOpenSettings,
                    onNavigate = onNavigate
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

/** The multicolour "Google" wordmark, drawn with text runs. */
@Composable
fun GoogleWordmark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val letters = listOf(
            "G" to GoogleBrand.Blue,
            "o" to GoogleBrand.Red,
            "o" to GoogleBrand.Yellow,
            "g" to GoogleBrand.Blue,
            "l" to GoogleBrand.Green,
            "e" to GoogleBrand.Red
        )
        letters.forEach { (ch, color) ->
            Text(
                text = ch,
                color = color,
                fontSize = 52.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-1).sp
            )
        }
    }
}

@Composable
private fun NtpSearchPill(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.horizontalGradient(
                listOf(androidx.compose.ui.graphics.Color(0xFF3C4043), androidx.compose.ui.graphics.Color(0xFF303134))
            ))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = ChromeColors.TextPrimary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            "Search",
            color = ChromeColors.TextSecondary,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f)
        )
        Text("🎤", fontSize = 17.sp)
        Spacer(modifier = Modifier.width(14.dp))
        Text("📷", fontSize = 17.sp)
    }
}

@Composable
private fun GoogleOfferedIn(onBangla: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Google offered in:  ",
            color = ChromeColors.TextSecondary,
            fontSize = 12.5.sp
        )
        Text(
            "বাংলা",
            color = ChromeColors.Accent,
            fontSize = 12.5.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onBangla)
                .padding(horizontal = 2.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun TrendingRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.TrendingUp,
                    contentDescription = null,
                    tint = ChromeColors.TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(18.dp))
                Column {
                    Text(
                        title,
                        color = ChromeColors.TextPrimary,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            color = ChromeColors.TextSecondary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp)
                .height(0.6.dp)
                .background(ChromeColors.Divider.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun NtpFooter(onOpenSettings: () -> Unit, onNavigate: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Dark theme: on", color = ChromeColors.TextSecondary, fontSize = 13.sp)
        Spacer(modifier = Modifier.weight(1f))
        FooterLink("Settings", onOpenSettings)
        Spacer(modifier = Modifier.width(18.dp))
        FooterLink("Privacy") { onNavigate("https://policies.google.com/privacy") }
        Spacer(modifier = Modifier.width(18.dp))
        FooterLink("Terms") { onNavigate("https://policies.google.com/terms") }
    }
}

@Composable
private fun FooterLink(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = ChromeColors.TextPrimary,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    )
}

/**
 * Trending queries. Chrome populates this from the discover feed; we derive a
 * few rows from the user's recent history and fall back to stable defaults so
 * the surface always looks like Chrome's.
 */
private fun trendingQueries(history: List<HistoryEntity>): List<Triple<String, String?, String>> {
    val fromHistory = history
        .map { it.url.removePrefix("https://").removePrefix("http://") }
        .map { it.removePrefix("www.") }
        .distinct()
        .take(5)
        .map { host ->
            Triple(
                host.substringBefore("/").ifBlank { "google.com" },
                "From your history",
                "https://$host"
            )
        }

    val defaults = listOf(
        Triple("Trending on Google", null, "https://trends.google.com/trends/trendingsearches/daily"),
        Triple("Top stories", "Google News", "https://news.google.com"),
        Triple("Weather in Dhaka", null, "https://www.google.com/search?q=weather+in+dhaka"),
        Triple("Explore", "Google Discover", "https://www.google.com"),
        Triple("Sports", "Live scores", "https://www.google.com/search?q=live+scores")
    )

    return (fromHistory + defaults).distinctBy { it.first }.take(7)
}
