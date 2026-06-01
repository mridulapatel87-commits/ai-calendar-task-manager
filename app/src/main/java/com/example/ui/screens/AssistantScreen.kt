package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AIParsedIntent
import com.example.data.AIGeneratedTodoList
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.ChatMessage
import com.example.ui.viewmodel.MessageSender
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAiLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
    
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    // Set up native Android Speech Recognition Launcher
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data
                val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val spokenText = results?.firstOrNull() ?: ""
                if (spokenText.isNotEmpty()) {
                    viewModel.handleVoiceCommand(spokenText)
                }
            }
        }
    )

    // Automatically scroll to the newest message when one arrives
    LaunchedEffect(chatMessages.size, isAiLoading) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Suggested Quick Action Pills
        QuickActionBanner(
            onOptimizeClick = { viewModel.optimizeSchedule() },
            onAuditClick = { viewModel.performTimeAudit() },
            onSummaryClick = { viewModel.summarizeDay() }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))

        // Chats & Assistant Work Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(chatMessages, key = { it.id }) { message ->
                    ChatBubble(
                        message = message,
                        onApproveIntent = { viewModel.approveAIParsedIntent(message.id) },
                        onRejectIntent = { viewModel.rejectAIParsedIntent(message.id) },
                        onApproveList = { viewModel.approveAITodoList(message.id) },
                        onRejectList = { viewModel.rejectAITodoList(message.id) }
                    )
                }

                if (isAiLoading) {
                    item {
                        AiTypingIndicator()
                    }
                }
            }
        }

        // Bottom Input Console
        Surface(
            tonalElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth()
            ) {
                // Voice Recognition Mic Button
                IconButton(
                    onClick = {
                        try {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe a task/event, or say a goal!")
                            }
                            speechRecognizerLauncher.launch(intent)
                        } catch (e: Exception) {
                            // Handler for devices lacking speech drivers
                            viewModel.sendMessage("Error: Speaking capabilities are not supported on this device.")
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(NeonViolet.copy(alpha = 0.15f), NeonFuchsia.copy(alpha = 0.15f)))
                        )
                        .border(1.dp, NeonViolet.copy(alpha = 0.4f), CircleShape)
                        .testTag("ai_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice Input",
                        tint = NeonViolet,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Chat Input field
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { 
                        Text(
                            text = "Ask Aero or write commands...", 
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        ) 
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .testTag("ai_chat_input"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.trim().isNotEmpty()) {
                                viewModel.sendMessage(inputText)
                                inputText = ""
                            }
                        }
                    )
                )

                // Send Button
                val isSendEnabled = inputText.trim().isNotEmpty()
                IconButton(
                    onClick = {
                        if (isSendEnabled) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = isSendEnabled,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSendEnabled) {
                                Brush.linearGradient(listOf(NeonViolet, NeonFuchsia))
                            } else {
                                Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.1f), Color.Gray.copy(alpha = 0.1f)))
                            }
                        )
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = if (isSendEnabled) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionBanner(
    onOptimizeClick: () -> Unit,
    onAuditClick: () -> Unit,
    onSummaryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 16.dp)
    ) {
        Text(
            text = "AI CO-PILOT ACTIONS",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                letterSpacing = 1.sp
            ),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                QuickActionChip(
                    text = "Optimize Schedule",
                    icon = Icons.Outlined.EditCalendar,
                    colors = listOf(NeonViolet, NeonIndigo),
                    onClick = onOptimizeClick,
                    tag = "ai_action_optimize"
                )
            }
            item {
                QuickActionChip(
                    text = "Time Management Audit",
                    icon = Icons.Outlined.Analytics,
                    colors = listOf(NeonIndigo, NeonFuchsia),
                    onClick = onAuditClick,
                    tag = "ai_action_audit"
                )
            }
            item {
                QuickActionChip(
                    text = "Summarize Plan",
                    icon = Icons.Outlined.Summarize,
                    colors = listOf(NeonFuchsia, NeonViolet),
                    onClick = onSummaryClick,
                    tag = "ai_action_summary"
                )
            }
        }
    }
}

@Composable
fun QuickActionChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: List<Color>,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(colors.map { it.copy(alpha = 0.08f) }))
            .border(1.dp, Brush.linearGradient(colors.map { it.copy(alpha = 0.4f) }), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = colors.first(),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
            )
        )
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    onApproveIntent: () -> Unit,
    onRejectIntent: () -> Unit,
    onApproveList: () -> Unit,
    onRejectList: () -> Unit
) {
    val isUser = message.sender == MessageSender.USER
    val isSystem = message.sender == MessageSender.SYSTEM

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isUser) 48.dp else 0.dp,
                end = if (isUser) 0.dp else 48.dp
            ),
        contentAlignment = if (isUser) Alignment.CenterEnd else if (isSystem) Alignment.Center else Alignment.CenterStart
    ) {
        if (isSystem) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Sender indicator
                Text(
                    text = if (isUser) "You" else "Aero Assistant ✨",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) NeonViolet else NeonFuchsia
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                // Message Text Panel
                Card(
                    modifier = Modifier
                        .wrapContentSize()
                        .testTag("chat_bubble_${message.id}"),
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUser) {
                            Color.Transparent
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        }
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (isUser) {
                                    Modifier.background(Brush.linearGradient(listOf(NeonViolet, NeonFuchsia)))
                                } else {
                                    Modifier.border(1.dp, NeonFuchsia.copy(alpha = 0.15f), RoundedCornerShape(
                                        topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp
                                    ))
                                }
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                lineHeight = 20.sp
                            )
                        )
                    }
                }

                // Interactive Intent Cards (Task/Event Creation confirmation)
                if (message.parsedIntent != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    AIParsedIntentCard(
                        intent = message.parsedIntent,
                        isPending = message.isPendingApproval,
                        onApprove = onApproveIntent,
                        onReject = onRejectIntent
                    )
                }

                // Interactive Checklist Card
                if (message.generatedTodoList != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    AITodoListCard(
                        todoList = message.generatedTodoList,
                        isPending = message.isPendingApproval,
                        onApprove = onApproveList,
                        onReject = onRejectList
                    )
                }
            }
        }
    }
}

@Composable
fun AIParsedIntentCard(
    intent: AIParsedIntent,
    isPending: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NeonViolet.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .testTag("ai_parsed_intent_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (intent.type.lowercase() == "event") NeonViolet.copy(alpha = 0.15f) else NeonEmerald.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (intent.type.lowercase() == "event") Icons.Default.EventNote else Icons.Default.DoneAll,
                        contentDescription = "Intent Category Icon",
                        tint = if (intent.type.lowercase() == "event") NeonViolet else NeonEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "PROPOSED AI ACTION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NeonViolet,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Text(
                        text = "Insert " + intent.type.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            // Action Metadata Description
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = intent.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                if (intent.description.isNotEmpty()) {
                    Text(
                        text = intent.description,
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }

            // Specs Layout
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Due / Time Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WatchLater, 
                        contentDescription = "Time spec", 
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    val dateLabel = when (intent.dateOffsetDays) {
                        0 -> "Today"
                        1 -> "Tomorrow"
                        else -> "In ${intent.dateOffsetDays} days"
                    }
                    val timeLabel = if (intent.type == "event") " at " + intent.startTime else ""
                    Text(
                        text = "$dateLabel$timeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Priority Badge
                val (priLabel, priColor) = when (intent.priority) {
                    2 -> "High" to PriorityHigh
                    1 -> "Medium" to PriorityMedium
                    else -> "Low" to PriorityLow
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(priColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(priColor)
                    )
                    Text(
                        text = priLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = priColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Category Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = intent.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isPending) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Refuse Task
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("intent_reject_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Ignore")
                    }

                    // Save Task
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("intent_approve_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonViolet
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AddCircle, contentDescription = "", modifier = Modifier.size(16.dp))
                            Text("Schedule Item")
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = "Created", tint = NeonEmerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Successfully added to your " + if(intent.type=="event") "Timeline" else "Quests",
                        style = MaterialTheme.typography.labelSmall.copy(color = NeonEmerald, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun AITodoListCard(
    todoList: AIGeneratedTodoList,
    isPending: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NeonFuchsia.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .testTag("ai_todo_list_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NeonFuchsia.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlaylistAddCheck,
                        contentDescription = "Checklists",
                        tint = NeonFuchsia,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "AUTO-GENERATED TO-DO LIST",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NeonFuchsia,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Text(
                        text = todoList.listTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            // Scrollable task preview rows inside card
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                todoList.tasks.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val priColor = when(task.priority) {
                            2 -> PriorityHigh
                            1 -> PriorityMedium
                            else -> PriorityLow
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(priColor)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                            )
                            if (task.description.isNotEmpty()) {
                                Text(
                                    text = task.description,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                )
                            }
                        }
                        Text(
                            text = task.category,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Black
                            ),
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            if (isPending) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Refuse List
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("list_reject_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Decline")
                    }

                    // Save List
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("list_approve_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonFuchsia
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PlaylistAdd, contentDescription = "", modifier = Modifier.size(18.dp))
                            Text("Create Quests")
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = "Created", tint = NeonEmerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Checklist elements successfully generated & saved!",
                        style = MaterialTheme.typography.labelSmall.copy(color = NeonEmerald, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun AiTypingIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // AI logo profile shape
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(NeonViolet, NeonFuchsia))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Aero",
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
        }

        Card(
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 4.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ),
            modifier = Modifier.testTag("ai_typing_indicator")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aero is thinking",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                )
                
                // Pulsing dot simulation in Text
                var dotCount by remember { mutableStateOf(1) }
                LaunchedEffect(Unit) {
                    while (true) {
                        kotlinx.coroutines.delay(500)
                        dotCount = (dotCount % 3) + 1
                    }
                }
                Text(
                    text = ".".repeat(dotCount),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NeonFuchsia,
                        fontWeight = FontWeight.Black
                    )
                )
            }
        }
    }
}
