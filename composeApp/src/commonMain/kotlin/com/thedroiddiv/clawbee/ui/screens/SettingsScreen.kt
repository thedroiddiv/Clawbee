package com.thedroiddiv.clawbee.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.thedroiddiv.clawbee.shared.domain.auth.AutoRefreshInterval
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.thedroiddiv.clawbee.ui.vector.ArrowBack
import com.thedroiddiv.clawbee.ui.vector.Settings
import com.thedroiddiv.clawbee.ui.viewmodel.SettingsViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.UpdateKeyState
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val viewModel: SettingsViewModel = koinViewModel()
    val claudeKeyMasked by viewModel.claudeKeyMasked.collectAsState()
    val isGitHubConnected by viewModel.isGitHubConnected.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val autoRefreshInterval by viewModel.autoRefreshInterval.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(updateState) {
        when (updateState) {
            is UpdateKeyState.Success -> {
                snackbarHostState.showSnackbar("Credentials updated successfully.")
                viewModel.resetUpdateState()
            }
            is UpdateKeyState.Error -> {
                snackbarHostState.showSnackbar((updateState as UpdateKeyState.Error).message)
                viewModel.resetUpdateState()
            }
            else -> Unit
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = ArrowBack,
                            contentDescription = "Back"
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
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            CredentialSection(
                title = "Claude API Key",
                isConnected = claudeKeyMasked != null,
                maskedValue = claudeKeyMasked,
                inputLabel = "New API Key",
                inputPlaceholder = "sk-ant-...",
                isLoading = updateState is UpdateKeyState.Loading,
                onUpdate = { viewModel.updateClaudeApiKey(it) },
                onRevoke = { viewModel.revokeClaudeApiKey() }
            )

            HorizontalDivider()

            AutoRefreshSection(
                currentInterval = autoRefreshInterval,
                onIntervalSelected = viewModel::setAutoRefreshInterval,
            )

            HorizontalDivider()

            CredentialSection(
                title = "GitHub Token",
                isConnected = isGitHubConnected,
                maskedValue = if (isGitHubConnected) "Connected" else null,
                inputLabel = "New GitHub PAT",
                inputPlaceholder = "ghp_...",
                isLoading = updateState is UpdateKeyState.Loading,
                onUpdate = { viewModel.updateGitHubPat(it) },
                onRevoke = { viewModel.revokeGitHubPat() }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AutoRefreshSection(
    currentInterval: AutoRefreshInterval,
    onIntervalSelected: (AutoRefreshInterval) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Auto-Refresh", style = MaterialTheme.typography.titleMedium)
        Text(
            "Automatically sync branches in the background.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Interval", style = MaterialTheme.typography.bodyMedium)
            androidx.compose.foundation.layout.Box {
                TextButton(onClick = { showMenu = true }) {
                    Text(currentInterval.displayName)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    AutoRefreshInterval.entries.forEach { interval ->
                        DropdownMenuItem(
                            text = { Text(interval.displayName) },
                            onClick = {
                                onIntervalSelected(interval)
                                showMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CredentialSection(
    title: String,
    isConnected: Boolean,
    maskedValue: String?,
    inputLabel: String,
    inputPlaceholder: String,
    isLoading: Boolean,
    onUpdate: (String) -> Unit,
    onRevoke: () -> Unit,
) {
    var inputValue by remember { mutableStateOf("") }
    var showValue by remember { mutableStateOf(false) }
    var showRevokeDialog by remember { mutableStateOf(false) }

    if (showRevokeDialog) {
        AlertDialog(
            onDismissRequest = { showRevokeDialog = false },
            title = { Text("Revoke $title?") },
            text = { Text("This will remove the stored credential. You can add a new one at any time.") },
            confirmButton = {
                Button(
                    onClick = { onRevoke(); showRevokeDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Revoke") }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (isConnected) "Connected" else "Not connected",
                style = MaterialTheme.typography.labelMedium,
                color = if (isConnected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (maskedValue != null) {
            Text(
                text = maskedValue,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = inputValue,
            onValueChange = { inputValue = it },
            label = { Text(inputLabel) },
            placeholder = { Text(inputPlaceholder) },
            visualTransformation = if (showValue) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(onClick = { showValue = !showValue }) {
                    Text(if (showValue) "Hide" else "Show")
                }
            },
            enabled = !isLoading
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onUpdate(inputValue) },
                enabled = inputValue.isNotBlank() && !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Update")
            }

            if (isConnected) {
                Button(
                    onClick = { showRevokeDialog = true },
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(),
                    modifier = Modifier.weight(1f)
                ) { Text("Revoke") }
            }
        }
    }
}
