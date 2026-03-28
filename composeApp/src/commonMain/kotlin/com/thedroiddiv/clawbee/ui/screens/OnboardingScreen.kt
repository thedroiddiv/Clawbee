package com.thedroiddiv.clawbee.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.thedroiddiv.clawbee.ui.viewmodel.OnboardingStep
import com.thedroiddiv.clawbee.ui.viewmodel.OnboardingViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.StepValidationState
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val viewModel: OnboardingViewModel = koinViewModel()
    val currentStep by viewModel.currentStep.collectAsState()
    val validationState by viewModel.validationState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(validationState) {
        if (validationState is StepValidationState.Error) {
            snackbarHostState.showSnackbar((validationState as StepValidationState.Error).message)
            viewModel.resetValidationState()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .imePadding()
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Step progress indicator
            val stepIndex = currentStep.ordinal
            val totalSteps = OnboardingStep.entries.size
            LinearProgressIndicator(
                progress = { (stepIndex + 1).toFloat() / totalSteps },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Step ${stepIndex + 1} of $totalSteps",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            Box(modifier = Modifier.weight(1f)) {
                when (currentStep) {
                    OnboardingStep.CLAUDE_AUTH -> ClaudeAuthStep(
                        validationState = validationState,
                        onContinue = { apiKey -> viewModel.validateAndSaveClaudeKey(apiKey) }
                    )
                    OnboardingStep.GITHUB_AUTH -> GitHubAuthStep(
                        validationState = validationState,
                        onContinue = { pat -> viewModel.validateAndSaveGitHubPat(pat) },
                        onSkip = { viewModel.skipGitHub() },
                        onBack = { viewModel.goBack() }
                    )
                    OnboardingStep.CONFIRMATION -> ConfirmationStep(
                        onComplete = onComplete,
                        onBack = { viewModel.goBack() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClaudeAuthStep(
    validationState: StepValidationState,
    onContinue: (String) -> Unit,
) {
    var apiKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    val isLoading = validationState is StepValidationState.Loading

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Connect Claude Code", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Enter your Anthropic API key to enable AI-powered code conversations.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("Anthropic API Key") },
            placeholder = { Text("sk-ant-...") },
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(onClick = { showKey = !showKey }) {
                    Text(if (showKey) "Hide" else "Show")
                }
            },
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { onContinue(apiKey) },
            enabled = apiKey.isNotBlank() && !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Validating\u2026")
            } else {
                Text("Continue")
            }
        }
    }
}

@Composable
private fun GitHubAuthStep(
    validationState: StepValidationState,
    onContinue: (String) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    var pat by remember { mutableStateOf("") }
    var showPat by remember { mutableStateOf(false) }
    val isLoading = validationState is StepValidationState.Loading

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Connect GitHub", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Add a GitHub Personal Access Token to access private repositories.\nRequired scopes: repo, read:user",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = pat,
            onValueChange = { pat = it },
            label = { Text("GitHub Personal Access Token") },
            placeholder = { Text("ghp_...") },
            visualTransformation = if (showPat) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(onClick = { showPat = !showPat }) {
                    Text(if (showPat) "Hide" else "Show")
                }
            },
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { onContinue(pat) },
            enabled = pat.isNotBlank() && !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Validating\u2026")
            } else {
                Text("Connect GitHub")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack, enabled = !isLoading) { Text("Back") }
            TextButton(onClick = onSkip, enabled = !isLoading) { Text("Skip for now") }
        }
    }
}

@Composable
private fun ConfirmationStep(
    onComplete: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("You're all set!", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your credentials are stored securely. You can update or revoke them at any time from Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(onClick = onComplete, modifier = Modifier.fillMaxWidth()) {
            Text("Add Your First Repo")
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}
