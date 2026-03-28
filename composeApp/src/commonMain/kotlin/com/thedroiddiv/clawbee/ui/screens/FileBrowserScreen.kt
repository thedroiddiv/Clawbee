package com.thedroiddiv.clawbee.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.thedroiddiv.clawbee.shared.domain.repo.FileTreeNode
import com.thedroiddiv.clawbee.shared.domain.repo.RepoFileModel
import com.thedroiddiv.clawbee.shared.domain.repo.fileExtension
import com.thedroiddiv.clawbee.ui.vector.ArrowBack
import com.thedroiddiv.clawbee.ui.viewmodel.FileBrowserViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileBrowserScreen(
    repoId: String,
    branch: String,
    onFileSelected: (filePath: String) -> Unit,
    onBack: () -> Unit = {},
    // When non-null, files can be selected for chat attachment
    onAttachFiles: ((Set<RepoFileModel>) -> Unit)? = null,
) {
    val viewModel: FileBrowserViewModel = koinViewModel { parametersOf(repoId, branch) }
    val searchQuery by viewModel.searchQuery.collectAsState()
    val fileTree by viewModel.fileTree.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val expandedPaths by viewModel.expandedPaths.collectAsState()
    val selectedFiles by viewModel.selectedFiles.collectAsState()
    val isSearching = searchQuery.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Files") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (onAttachFiles != null && selectedFiles.isNotEmpty()) {
                        TextButton(onClick = {
                            onAttachFiles(selectedFiles)
                            viewModel.clearSelection()
                        }) {
                            Text("Attach (${selectedFiles.size})")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::updateSearch,
                placeholder = { Text("Search files…") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (fileTree.isEmpty() && !isSearching) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No files indexed yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (isSearching) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(searchResults, key = { it.id }) { file ->
                        FileRow(
                            name = file.path,
                            icon = fileIcon(file.name.substringAfterLast('.', "")),
                            depth = 0,
                            isSelected = selectedFiles.any { it.id == file.id },
                            showCheckbox = onAttachFiles != null,
                            onClick = { onFileSelected(file.path) },
                            onToggleSelect = { viewModel.toggleSelectFile(file) }
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    fun renderNodes(nodes: List<FileTreeNode>) {
                        nodes.forEach { node ->
                            when (node) {
                                is FileTreeNode.Directory -> {
                                    val isExpanded = expandedPaths.contains(node.path)
                                    item(key = "dir_${node.path}") {
                                        DirectoryRow(
                                            name = node.name,
                                            depth = node.depth,
                                            isExpanded = isExpanded,
                                            onClick = { viewModel.toggleExpand(node.path) }
                                        )
                                    }
                                    if (isExpanded) renderNodes(node.children)
                                }
                                is FileTreeNode.File -> {
                                    item(key = "file_${node.path}") {
                                        FileRow(
                                            name = node.name,
                                            icon = fileIcon(node.fileExtension()),
                                            depth = node.depth,
                                            isSelected = selectedFiles.any { it.id == node.fileModel.id },
                                            showCheckbox = onAttachFiles != null,
                                            onClick = { onFileSelected(node.path) },
                                            onToggleSelect = { viewModel.toggleSelectFile(node.fileModel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    renderNodes(fileTree)
                }
            }
        }
    }
}

@Composable
private fun DirectoryRow(
    name: String,
    depth: Int,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                start = (16 + depth * 16).dp,
                end = 16.dp,
                top = 6.dp,
                bottom = 6.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(if (isExpanded) "▼" else "▶", style = MaterialTheme.typography.labelSmall)
        Text("📁", style = MaterialTheme.typography.bodyMedium)
        Text(name, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FileRow(
    name: String,
    icon: String,
    depth: Int,
    isSelected: Boolean,
    showCheckbox: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                start = (16 + depth * 16).dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 4.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showCheckbox) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() }
            )
        }
        Text(icon, style = MaterialTheme.typography.bodyMedium)
        Text(
            name,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun fileIcon(extension: String): String = when (extension.lowercase()) {
    "kt", "kts" -> "🟣"
    "java" -> "☕"
    "swift" -> "🟠"
    "py" -> "🐍"
    "js", "ts", "jsx", "tsx" -> "🟡"
    "html", "htm" -> "🌐"
    "css", "scss", "sass" -> "🎨"
    "json" -> "📋"
    "xml" -> "📄"
    "md", "mdx" -> "📝"
    "yaml", "yml" -> "⚙️"
    "toml" -> "⚙️"
    "sh", "bash", "zsh" -> "🖥️"
    "gradle" -> "🐘"
    "sql" -> "🗄️"
    "png", "jpg", "jpeg", "gif", "svg", "webp" -> "🖼️"
    "pdf" -> "📕"
    else -> "📄"
}
