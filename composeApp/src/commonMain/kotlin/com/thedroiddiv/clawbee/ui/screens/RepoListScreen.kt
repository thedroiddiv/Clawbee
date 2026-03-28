package com.thedroiddiv.clawbee.ui.screens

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thedroiddiv.clawbee.shared.domain.repo.BranchModel
import com.thedroiddiv.clawbee.shared.domain.repo.RepoModel
import com.thedroiddiv.clawbee.ui.components.ForcePushWarningDialog
import com.thedroiddiv.clawbee.ui.components.OfflineBanner
import com.thedroiddiv.clawbee.ui.vector.Add
import com.thedroiddiv.clawbee.ui.vector.Close
import com.thedroiddiv.clawbee.ui.vector.Refresh
import com.thedroiddiv.clawbee.ui.vector.Settings
import com.thedroiddiv.clawbee.ui.viewmodel.AddRepoState
import com.thedroiddiv.clawbee.ui.viewmodel.RepoListViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoListScreen(
    onOpenChat: (repoId: String, branch: String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel: RepoListViewModel = koinViewModel()
    val repos by viewModel.repos.collectAsState()
    val branchesMap by viewModel.branchesMap.collectAsState()
    val selectedBranchMap by viewModel.selectedBranchMap.collectAsState()
    val indexingMap by viewModel.indexingMap.collectAsState()
    val errorMap by viewModel.errorMap.collectAsState()
    val addRepoState by viewModel.addRepoState.collectAsState()
    val forcePushAlert by viewModel.forcePushAlert.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val rateLimitMessage by viewModel.rateLimitMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(addRepoState) {
        when (addRepoState) {
            is AddRepoState.Success -> {
                snackbarHostState.showSnackbar("Added ${(addRepoState as AddRepoState.Success).repoName}")
                viewModel.resetAddRepoState()
            }
            is AddRepoState.Error -> {
                snackbarHostState.showSnackbar((addRepoState as AddRepoState.Error).message)
                viewModel.resetAddRepoState()
            }
            else -> Unit
        }
    }

    LaunchedEffect(rateLimitMessage) {
        if (rateLimitMessage != null) {
            snackbarHostState.showSnackbar(rateLimitMessage!!)
            viewModel.clearRateLimitMessage()
        }
    }

    LaunchedEffect(repos) {
        repos.forEach { repo -> viewModel.loadBranchesFor(repo.id) }
    }

    if (showAddDialog) {
        AddRepoDialog(
            isLoading = addRepoState is AddRepoState.Loading,
            onConfirm = { url ->
                viewModel.addRepo(url)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    (addRepoState as? AddRepoState.LargeRepoWarning)?.let { warning ->
        AlertDialog(
            onDismissRequest = { viewModel.resetAddRepoState() },
            title = { Text("Large Repository") },
            text = {
                val sizeMb = warning.preview.sizeKb / 1024
                Text(
                    "${warning.preview.fullName} is approximately ${sizeMb} MB. " +
                    "Indexing may take a while and use significant storage. Continue?"
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmAddLargeRepo() }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resetAddRepoState() }) { Text("Cancel") }
            }
        )
    }

    forcePushAlert?.let { alert ->
        ForcePushWarningDialog(
            branchName = alert.branchName,
            remoteHeadSha = alert.remoteHeadSha,
            onConfirm = { viewModel.confirmForceSync() },
            onDismiss = { viewModel.dismissForcePushAlert() }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Repositories") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(
                    imageVector = Add,
                    contentDescription = "Add"
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!isOnline) { OfflineBanner() }

            if (repos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No repositories yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Tap + to add a GitHub repository",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
                ) {
                    items(repos, key = { it.id }) { repo ->
                        val branches = branchesMap[repo.id] ?: emptyList()
                        val selectedBranchName = selectedBranchMap[repo.id] ?: repo.defaultBranch
                        val selectedBranch = branches.firstOrNull { it.name == selectedBranchName }
                        val indexingProgress = indexingMap[repo.id]
                        val error = errorMap[repo.id]

                        RepoCard(
                            repo = repo,
                            branches = branches,
                            selectedBranch = selectedBranch,
                            isIndexing = indexingProgress != null,
                            indexProgress = indexingProgress,
                            error = error,
                            onBranchSelected = { branchName -> viewModel.selectBranch(repo.id, branchName) },
                            onSync = { viewModel.syncBranch(repo.id, selectedBranchName) },
                            onDelete = { viewModel.deleteRepo(repo.id) },
                            onErrorDismiss = { viewModel.clearError(repo.id) },
                            onOpenChat = { onOpenChat(repo.id, selectedBranchName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoCard(
    repo: RepoModel,
    branches: List<BranchModel>,
    selectedBranch: BranchModel?,
    isIndexing: Boolean,
    indexProgress: Pair<Int, Int>?,
    error: String?,
    onBranchSelected: (String) -> Unit,
    onSync: () -> Unit,
    onDelete: () -> Unit,
    onErrorDismiss: () -> Unit,
    onOpenChat: () -> Unit,
) {
    var showBranchMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Remove ${repo.name}?") },
            text = { Text("This removes the repo and all indexed files from local storage. Chat history is preserved.") },
            confirmButton = {
                Button(
                    onClick = { onDelete(); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = repo.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text =repo.owner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSync, enabled = !isIndexing) {
                        if (isIndexing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Refresh,
                                contentDescription = "Retry"
                            )
                        }
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Close,
                            contentDescription = "Retry"
                        )
                    }
                }
            }

            // Branch selector
            Box {
                TextButton(
                    onClick = { if (branches.isNotEmpty()) showBranchMenu = true },
                    enabled = branches.isNotEmpty()
                ) {
                    Text("⎇ ${selectedBranch?.name ?: "loading…"}")
                }
                DropdownMenu(
                    expanded = showBranchMenu,
                    onDismissRequest = { showBranchMenu = false }
                ) {
                    branches.forEach { branch ->
                        DropdownMenuItem(
                            text = { Text(branch.name) },
                            onClick = { onBranchSelected(branch.name); showBranchMenu = false }
                        )
                    }
                }
            }

            // Commit info
            if (selectedBranch != null) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = selectedBranch.commitMessage?.take(72) ?: "No commit info",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            selectedBranch.shortSha,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        selectedBranch.commitAuthor?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        selectedBranch.commitTimestamp?.take(10)?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Indexing progress
            if (isIndexing) {
                val (indexed, total) = indexProgress ?: (0 to 0)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { if (total > 0) indexed.toFloat() / total else 0f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Indexing files… $indexed / $total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Error
            if (error != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onErrorDismiss) { Text("Dismiss") }
                }
            }

            // Open chat button
            Button(
                onClick = onOpenChat,
                enabled = !isIndexing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Chat")
            }
        }
    }
}

@Composable
private fun AddRepoDialog(
    isLoading: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Add Repository") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter a GitHub repository URL",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("GitHub URL") },
                    placeholder = { Text("https://github.com/owner/repo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(url) },
                enabled = url.isNotBlank() && !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancel") }
        }
    )
}
