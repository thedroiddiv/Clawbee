package com.thedroiddiv.clawbee.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun ForcePushWarningDialog(
    branchName: String,
    remoteHeadSha: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Text("⚠️", style = MaterialTheme.typography.headlineMedium)
        },
        title = {
            Text("Remote history changed on $branchName")
        },
        text = {
            Text(
                "The remote history for \"$branchName\" differs from your local copy " +
                "(remote HEAD: ${remoteHeadSha.take(7)}). This is likely due to a force push.\n\n" +
                "Continuing will delete your local file index and re-fetch from remote. " +
                "Your chat history will be preserved."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Re-fetch from remote")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep local")
            }
        }
    )
}
