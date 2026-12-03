package com.browserbro.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.browserbro.app.ai.AiAction
import com.browserbro.app.ai.ChatMessage
import com.browserbro.app.ai.Role

/** Browser Bro's AI assistant, styled to sit inside Chrome's dark shell. */
@Composable
fun ChatPanel(
    messages: List<ChatMessage>,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChromeColors.Surface)
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Browser Bro",
                        color = ChromeColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Ask, or tell it what to do on the page",
                        color = ChromeColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                }
                IconButton(onClick = onStop) {
                    Icon(
                        Icons.Filled.Stop,
                        contentDescription = "Stop",
                        tint = ChromeColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Filled.Cancel,
                        contentDescription = "Close assistant",
                        tint = ChromeColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            ChromeDivider()

            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Try “open youtube and search for lofi”",
                        color = ChromeColors.TextSecondary,
                        fontSize = 12.5.sp
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    items(messages) { msg -> MessageBubble(msg) }
                }
            }

            ChromeDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ChromeColors.Omnibox)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (input.isEmpty()) {
                        Text(
                            "Ask Browser Bro…",
                            color = ChromeColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = ChromeColors.TextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(ChromeColors.Accent),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (input.isNotBlank()) {
                                onSend(input.trim())
                                input = ""
                            }
                        })
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (input.isNotBlank()) ChromeColors.Accent else ChromeColors.Omnibox),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = {
                        if (input.isNotBlank()) {
                            onSend(input.trim())
                            input = ""
                        }
                    }) {
                        Icon(
                            Icons.Filled.Send,
                            contentDescription = "Send",
                            tint = if (input.isNotBlank()) Color(0xFF202124) else ChromeColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == Role.USER
    val isAction = msg.role == Role.ACTION
    val bg = when {
        isUser -> ChromeColors.Accent
        isAction -> Color(0xFF2D2F31)
        else -> ChromeColors.Omnibox
    }
    val fg = when {
        isUser -> Color(0xFF202124)
        isAction -> ChromeColors.TextSecondary
        else -> ChromeColors.TextPrimary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
        ) {
            Text(
                text = if (isAction) "⚙ ${msg.text}" else msg.text,
                color = fg,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
fun PermissionDialog(action: AiAction, onApprove: () -> Unit, onDeny: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDeny,
        containerColor = ChromeColors.Surface,
        title = { Text("Allow this action?", color = ChromeColors.TextPrimary) },
        text = {
            Column {
                Text(
                    "Browser Bro wants to:",
                    color = ChromeColors.TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ChromeColors.Omnibox)
                ) {
                    Text(
                        action.summary,
                        color = ChromeColors.TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onApprove) {
                Text("Allow", color = ChromeColors.Accent)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDeny) {
                Text("Deny", color = ChromeColors.TextSecondary)
            }
        }
    )
}
