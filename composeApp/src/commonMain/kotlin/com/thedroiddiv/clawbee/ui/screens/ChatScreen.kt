package com.thedroiddiv.clawbee.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.thedroiddiv.clawbee.shared.domain.chat.ChatMessageModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.ui.components.MessageContent
import com.thedroiddiv.clawbee.ui.components.OfflineBanner
import com.thedroiddiv.clawbee.ui.layout.TwoPaneLayout
import com.thedroiddiv.clawbee.ui.vector.ArrowBack
import com.thedroiddiv.clawbee.ui.vector.Files
import com.thedroiddiv.clawbee.ui.vector.Send
import com.thedroiddiv.clawbee.ui.viewmodel.ChatViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    repoId: String,
    branch: String,
    onBack: () -> Unit,
    isWide: Boolean = false,
    onOpenFileBrowser: () -> Unit = {},
    onOpenFile: (filePath: String) -> Unit = {},
) {
    val viewModel: ChatViewModel = koinViewModel { parametersOf(repoId, branch) }
    val messages by viewModel.messages.collectAsState()
    val attachedFiles by viewModel.attachedFiles.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val error by viewModel.error.collectAsState()
    val contextWarning by viewModel.contextWarning.collectAsState()
    val repo by viewModel.repo.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val mentionSuggestions by viewModel.mentionSuggestions.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(error) {
        if (error != null) {
            snackbarHostState.showSnackbar(error!!)
            viewModel.clearError()
        }
    }

    LaunchedEffect(contextWarning) {
        if (contextWarning != null) {
            snackbarHostState.showSnackbar(contextWarning!!)
            viewModel.clearContextWarning()
        }
    }

    TwoPaneLayout(
        isWide = isWide,
        primaryPane = {
            ChatPane(
                repoName = repo?.name ?: repoId,
                branch = branch,
                messages = messages,
                attachedFiles = attachedFiles,
                mentionSuggestions = mentionSuggestions,
                isSending = isSending,
                isOnline = isOnline,
                snackbarHostState = snackbarHostState,
                onSend = viewModel::sendMessage,
                onDetachFile = viewModel::detachFile,
                onOpenFileBrowser = onOpenFileBrowser,
                onMentionQueryChange = viewModel::updateMentionQuery,
                onMentionSelect = { file ->
                    viewModel.attachFile(file)
                    viewModel.updateMentionQuery(null)
                },
                onFileClick = onOpenFile,
                onBack = onBack
            )
        },
        secondaryPane = {
            FileBrowserScreen(
                repoId = repoId,
                branch = branch,
                onFileSelected = { /* navigate handled in App.kt */ },
                onAttachFiles = { files -> files.forEach { viewModel.attachFile(it) } }
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ChatPane(
    repoName: String,
    branch: String,
    messages: List<ChatMessageModel>,
    attachedFiles: List<RepoFileModel>,
    mentionSuggestions: List<RepoFileModel>,
    isSending: Boolean,
    isOnline: Boolean,
    snackbarHostState: SnackbarHostState,
    onSend: (String) -> Unit,
    onDetachFile: (String) -> Unit,
    onOpenFileBrowser: () -> Unit,
    onMentionQueryChange: (String?) -> Unit,
    onMentionSelect: (RepoFileModel) -> Unit,
    onFileClick: (String) -> Unit,
    onBack: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }

    // Detect @mention pattern at end of input
    val mentionAtIdx = remember(inputText) { inputText.lastIndexOf('@') }
    val mentionQuery = remember(inputText, mentionAtIdx) {
        if (mentionAtIdx < 0) null
        else {
            val after = inputText.substring(mentionAtIdx + 1)
            if (!after.contains(' ')) after else null
        }
    }
    LaunchedEffect(mentionQuery) { onMentionQueryChange(mentionQuery) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(repoName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "⎇ $branch",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenFileBrowser) {
                        Icon(
                            imageVector = Files,
                            contentDescription = "Files"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            if (!isOnline) { OfflineBanner() }

            // Message list
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Ask anything about this codebase.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(messages, key = { it.id }) { message ->
                    MessageBubble(message = message, onFileClick = onFileClick)
                }
                if (isSending) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Claude is thinking…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            HorizontalDivider()

            // @mention suggestions
            if (mentionSuggestions.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    mentionSuggestions.forEach { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMentionSelect(file)
                                    inputText = if (mentionAtIdx >= 0) inputText.substring(0, mentionAtIdx) else inputText
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📄", style = MaterialTheme.typography.bodySmall)
                            Text(
                                file.path,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                HorizontalDivider()
            }

            // Attached file chips
            if (attachedFiles.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    attachedFiles.forEach { file ->
                        FilterChip(
                            selected = true,
                            onClick = { onDetachFile(file.id) },
                            label = { Text(file.name, style = MaterialTheme.typography.labelSmall) },
                            trailingIcon = {
                                Text("✕", style = MaterialTheme.typography.labelSmall)
                            }
                        )
                    }
                }
            }

            // Composer row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask about the code…") },
                    modifier = Modifier.weight(1f),
                    enabled = !isSending,
                    minLines = 1,
                    maxLines = 6,
                    shape = CircleShape,
                    trailingIcon =  {
                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    onSend(inputText.trim())
                                    inputText = ""
                                }
                            },
                            enabled = inputText.isNotBlank() && !isSending && isOnline
                        ) {
                            Icon(
                                imageVector = Send,
                                contentDescription = "Send"
                            )
                        }
                    }
                )

            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessageModel, onFileClick: (String) -> Unit) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp,
                    )
                )
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (isUser) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                MessageContent(
                    content = message.content,
                    modifier = Modifier.widthIn(max = 320.dp),
                    onFileClick = onFileClick,
                )
            }
        }
    }
}
