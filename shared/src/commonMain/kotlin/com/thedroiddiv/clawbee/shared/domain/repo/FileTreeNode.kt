package com.thedroiddiv.clawbee.shared.domain.repo

sealed class FileTreeNode {
    abstract val path: String
    abstract val name: String
    abstract val depth: Int

    data class Directory(
        override val path: String,
        override val name: String,
        override val depth: Int,
        val children: List<FileTreeNode> = emptyList(),
    ) : FileTreeNode()

    data class File(
        override val path: String,
        override val name: String,
        override val depth: Int,
        val fileModel: RepoFileModel,
    ) : FileTreeNode()
}

fun FileTreeNode.File.fileExtension(): String =
    name.substringAfterLast('.', "").lowercase()
