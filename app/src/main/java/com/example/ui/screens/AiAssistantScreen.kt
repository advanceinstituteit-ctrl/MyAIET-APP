package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.AiChatBubble

@Composable
fun AiAssistantScreen(
    viewModel: AiAssistantViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    var showQuizPromptDialog by remember { mutableStateOf(false) }
    var quizTopicInput by remember { mutableStateOf("Linux Administration & Docker") }
    val listState = rememberLazyListState()

    val quickPrompts = remember {
        listOf(
            "Explain TCP/IP vs OSI" to "Explain the TCP/IP model vs OSI 7-layer model step by step with real networking examples.",
            "Python Code Example" to "Write a clean Python OOP example demonstrating classes, inheritance, and exception handling.",
            "Linux Commands" to "Give me 10 essential Linux server administration commands with syntax and examples.",
            "Debug Code Error" to "Explain what causes NullPointerException in Java and KeyError in Python, and show how to fix both.",
            "Docker & K8s" to "Explain the difference between Docker containers and Kubernetes Pods with a simple deployment example."
        )
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("AIET AI Learning Assistant", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Powered by Gemini • Code, Linux, CCNA & Exam Prep",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = { showQuizPromptDialog = true },
                        modifier = Modifier.testTag("ai_practice_quiz_button")
                    ) {
                        Icon(Icons.Default.Quiz, contentDescription = "Generate Practice Quiz", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { viewModel.resetChat() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset chat")
                    }
                }
            }
        }

        // Quick Prompt Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AssistChip(
                    onClick = { showQuizPromptDialog = true },
                    label = { Text("Generate Practice Quiz") },
                    leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            items(quickPrompts) { (label, prompt) ->
                AssistChip(
                    onClick = { viewModel.sendPrompt(prompt) },
                    label = { Text(label) }
                )
            }
        }

        // Real Error Banner
        if (state.error != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.clearError() }) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss error")
                    }
                }
            }
        }

        // Interactive Structured Practice Quiz Card (if generated)
        if (state.loadingQuiz) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Generating structured MCQ quiz on ${state.practiceTopic}...", style = MaterialTheme.typography.bodySmall)
            }
        } else if (state.practiceQuestions.isNotEmpty()) {
            val picked = remember(state.practiceQuestions) { mutableStateMapOf<Int, Int>() }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI Practice Quiz: ${state.practiceTopic}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { viewModel.clearPracticeQuiz() }) { Text("Close") }
                    }
                    state.practiceQuestions.forEachIndexed { idx, q ->
                        val chosen = picked[idx]
                        Text("${idx + 1}. ${q.question}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        q.options.forEachIndexed { optIdx, opt ->
                            val isSelected = chosen == optIdx
                            val isCorrect = optIdx == q.correctIndex
                            val bgColor = when {
                                chosen == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                isCorrect -> SuccessGreen.copy(alpha = 0.2f)
                                isSelected && !isCorrect -> DangerRed.copy(alpha = 0.18f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            }
                            Surface(
                                color = bgColor,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (chosen == null) picked[idx] = optIdx }
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        if (chosen != null) {
                            Text(
                                text = "Explanation: ${q.explanation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.messages, key = { it.id }) { bubble ->
                ChatBubbleItem(bubble)
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask coding, Linux, networking, or AI doubts...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("ai_chat_input")
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(50.dp)
                        .clickable(enabled = !state.generating && inputText.isNotBlank()) {
                            val prompt = inputText
                            inputText = ""
                            viewModel.sendPrompt(prompt)
                        }
                        .testTag("ai_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.generating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send prompt",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuizPromptDialog) {
        AlertDialog(
            onDismissRequest = { showQuizPromptDialog = false },
            title = { Text("Generate AI Practice Quiz") },
            text = {
                OutlinedTextField(
                    value = quizTopicInput,
                    onValueChange = { quizTopicInput = it },
                    label = { Text("Topic (e.g., Python OOP, CCNA Subnetting, SQL Joins)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (quizTopicInput.isNotBlank()) {
                        viewModel.generatePracticeQuiz(quizTopicInput)
                        showQuizPromptDialog = false
                    }
                }) { Text("Generate 3 MCQs") }
            },
            dismissButton = {
                TextButton(onClick = { showQuizPromptDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ChatBubbleItem(bubble: AiChatBubble) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (bubble.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (bubble.fromUser) 18.dp else 4.dp,
                bottomEnd = if (bubble.fromUser) 4.dp else 18.dp
            ),
            color = if (bubble.fromUser) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                val hasCodeFence = bubble.text.contains("```")
                if (hasCodeFence) {
                    val segments = bubble.text.split("```")
                    segments.forEachIndexed { idx, seg ->
                        val cleaned = seg.trim()
                        if (cleaned.isNotEmpty()) {
                            if (idx % 2 == 1) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = cleaned,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = cleaned,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (bubble.fromUser) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (bubble.text.isBlank() && bubble.streaming) "Thinking..." else bubble.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (bubble.fromUser) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
