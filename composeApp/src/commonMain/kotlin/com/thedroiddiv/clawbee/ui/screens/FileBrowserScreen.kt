package com.thedroiddiv.clawbee.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun FileBrowserScreen(
    repoId: String,
    branch: String,
    onFileSelected: (filePath: String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("File Browser: $repoId (stub)", style = MaterialTheme.typography.headlineMedium)
    }
}
