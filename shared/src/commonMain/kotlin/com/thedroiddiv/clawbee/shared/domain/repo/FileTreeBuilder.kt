package com.thedroiddiv.clawbee.shared.domain.repo

/**
 * Builds a hierarchical tree from a flat list of [RepoFileModel]s.
 * Returns only top-level nodes; each [FileTreeNode.Directory] holds its children.
 */
fun buildFileTree(files: List<RepoFileModel>): List<FileTreeNode> {
    // Group files by their top-level path segment
    val root = mutableMapOf<String, MutableList<RepoFileModel>>()
    files.forEach { file ->
        val topLevel = file.path.substringBefore('/')
        root.getOrPut(topLevel) { mutableListOf() }.add(file)
    }

    return root.entries
        .sortedWith(compareBy({ !files.any { it.path == it.path && it.isDir } }, { it.key }))
        .map { (segment, group) ->
            buildNode(segment, segment, group, depth = 0)
        }
        .sortedWith(compareBy({ it is FileTreeNode.File }, { it.name }))
}

private fun buildNode(
    segment: String,
    fullPath: String,
    files: List<RepoFileModel>,
    depth: Int,
): FileTreeNode {
    val exactMatch = files.firstOrNull { it.path == fullPath }

    // It's a file if it matches exactly and is not a directory
    if (exactMatch != null && !exactMatch.isDir) {
        return FileTreeNode.File(
            path = fullPath,
            name = segment,
            depth = depth,
            fileModel = exactMatch,
        )
    }

    // Otherwise it's a directory — group children by next segment
    val childFiles = files.filter { it.path != fullPath }
    val childGroups = mutableMapOf<String, MutableList<RepoFileModel>>()

    childFiles.forEach { file ->
        val relativePath = if (file.path.startsWith("$fullPath/")) {
            file.path.removePrefix("$fullPath/")
        } else {
            file.path
        }
        val nextSegment = relativePath.substringBefore('/')
        childGroups.getOrPut(nextSegment) { mutableListOf() }.add(file)
    }

    val children = childGroups.entries
        .map { (childSegment, childGroup) ->
            buildNode(
                segment = childSegment,
                fullPath = "$fullPath/$childSegment",
                files = childGroup,
                depth = depth + 1,
            )
        }
        .sortedWith(compareBy({ it is FileTreeNode.File }, { it.name }))

    return FileTreeNode.Directory(
        path = fullPath,
        name = segment,
        depth = depth,
        children = children,
    )
}
