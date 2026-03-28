package com.thedroiddiv.clawbee.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thedroiddiv.clawbee.ui.layout.TwoPaneLayout

@Composable
fun ChatScreen(
    repoId: String,
    branch: String,
    isWide: Boolean = false,
    onOpenFileBrowser: () -> Unit = {},
) {
    TwoPaneLayout(
        isWide = isWide,
        primaryPane = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Chat: $repoId @ $branch (stub)", style = MaterialTheme.typography.headlineMedium)
            }
        },
        secondaryPane = {
            FileBrowserScreen(
                repoId = repoId,
                branch = branch,
                onFileSelected = { /* TODO: Phase 5 — attach to chat */ }
            )
        }
    )
}
