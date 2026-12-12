package com.bitecoach.app.ui.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch

/**
 * Full-screen NutritionCoach chat powered by Groq `llama-3.3-70b-versatile`.
 *
 * Layout:
 *  - [TopAppBar] with back button
 *  - [LazyColumn] of alternating user / coach chat bubbles
 *  - Sticky bottom input row with text field + send button
 *  - Optional "BiteCoach is thinking…" indicator while the LLM call is in-flight
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionCoachScreen(
    onBack: () -> Unit,
    viewModel: NutritionCoachViewModel = hiltViewModel(),
) {
    val uiState    by viewModel.uiState.collectAsState()
    val listState  = rememberLazyListState()
    val scope      = rememberCoroutineScope()

    // Auto-scroll to the latest message whenever the list grows or history loads
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            scope.launch {
                listState.animateScrollToItem(uiState.messages.size - 1)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Nutrition Coach") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        bottomBar = {
            Column {
                uiState.error?.let { err ->
                    Text(
                        text     = err,
                        color    = MaterialTheme.colorScheme.error,
                        style    = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                ChatInputBar(
                    text      = uiState.inputText,
                    onChange  = viewModel::onInputChange,
                    onSend    = viewModel::sendMessage,
                    enabled   = !uiState.isThinking,
                )
            }
        },
    ) { innerPadding ->
        // Show a spinner while Room history is being hydrated on first open
        if (uiState.isLoadingHistory) {
            Box(
                Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            state           = listState,
            contentPadding  = innerPadding,
            modifier        = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Welcome message if conversation is empty
            if (uiState.messages.isEmpty() && !uiState.isThinking) {
                item {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text  = "Ask me anything about your nutrition, grocery choices, or diet goals!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                    )
                }
            }

            items(uiState.messages) { msg ->
                ChatBubble(msg)
            }

            // Thinking indicator
            if (uiState.isThinking) {
                item {
                    Row(
                        modifier            = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        ThinkingBubble()
                    }
                }
            }
        }
    }
}

// ── Chat bubble ───────────────────────────────────────────────────────────────

@Composable
private fun ChatBubble(msg: ChatMessage) {
    val isUser      = msg.role == ChatMessage.Role.USER
    val bubbleColor = if (isUser) MaterialTheme.colorScheme.primaryContainer
                     else        MaterialTheme.colorScheme.surfaceVariant
    val textColor   = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer
                     else        MaterialTheme.colorScheme.onSurfaceVariant
    val alignment   = if (isUser) Arrangement.End else Arrangement.Start
    // User bubbles sit on the right with a max width; coach bubbles use the
    // full available width so long conversational replies aren't cramped.
    val bubbleModifier = if (isUser) {
        Modifier.widthIn(max = 280.dp)
    } else {
        Modifier.fillMaxWidth()
    }
    val cornerShape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }

    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = alignment,
    ) {
        Box(
            modifier = bubbleModifier
                .clip(cornerShape)
                .background(bubbleColor)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            if (isUser) {
                // User messages are plain text — render as-is.
                Text(
                    text  = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                )
            } else {
                // Coach messages: render with inline bold support and proper
                // paragraph spacing so multi-paragraph replies feel natural.
                CoachMessageText(text = msg.text, color = textColor)
            }
        }
    }
}

/**
 * Renders a coach reply with two lightweight enhancements over plain [Text]:
 *
 * 1. **Paragraph spacing** — blank lines in the model's output become visible
 *    gaps between paragraphs instead of collapsing into a single wall of text.
 * 2. **Inline bold** — `**word**` markers are rendered as bold spans so the
 *    model can naturally emphasise a product name or key figure.
 *
 * No external markdown library is required; this covers the patterns the LLM
 * actually produces in conversational replies.
 */
@Composable
private fun CoachMessageText(text: String, color: androidx.compose.ui.graphics.Color) {
    val paragraphs = text.trim().split(Regex("\\n{2,}"))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        paragraphs.forEach { paragraph ->
            Text(
                text  = paragraph.trim().toBoldAnnotatedString(),
                style = MaterialTheme.typography.bodyMedium,
                color = color,
            )
        }
    }
}

/**
 * Converts a string with `**word**` markers into an [AnnotatedString] where
 * the delimited spans are rendered bold. Everything outside the markers is
 * emitted as normal weight. Single newlines within a paragraph are preserved.
 */
private fun String.toBoldAnnotatedString() = buildAnnotatedString {
    val boldPattern = Regex("""\*\*(.+?)\*\*""")
    var cursor = 0
    boldPattern.findAll(this@toBoldAnnotatedString).forEach { match ->
        // Append the plain text before this bold span
        if (match.range.first > cursor) {
            append(this@toBoldAnnotatedString.substring(cursor, match.range.first))
        }
        // Append the bold span (group 1 = text without the ** markers)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(match.groupValues[1])
        }
        cursor = match.range.last + 1
    }
    // Append any remaining plain text after the last match
    if (cursor < this@toBoldAnnotatedString.length) {
        append(this@toBoldAnnotatedString.substring(cursor))
    }
}

// ── Thinking indicator ────────────────────────────────────────────────────────

@Composable
private fun ThinkingBubble() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text  = "BiteCoach is thinking…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ── Chat input bar ────────────────────────────────────────────────────────────

@Composable
private fun ChatInputBar(
    text: String,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
    enabled: Boolean,
) {
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value         = text,
                onValueChange = onChange,
                placeholder   = { Text("Ask a nutrition question…") },
                modifier      = Modifier.weight(1f),
                maxLines      = 4,
                enabled       = enabled,
                shape         = RoundedCornerShape(24.dp),
            )
            FilledIconButton(
                onClick  = onSend,
                enabled  = enabled && text.isNotBlank(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}
