package com.thedroiddiv.clawbee.shared.data.repo

private val binaryExtensions = setOf(
    "png", "jpg", "jpeg", "gif", "svg", "ico", "webp", "bmp", "tiff",
    "pdf", "zip", "tar", "gz", "rar", "7z", "exe", "dll", "so", "dylib",
    "class", "jar", "aar", "apk", "ipa", "dex",
    "mp3", "mp4", "wav", "avi", "mov", "mkv",
    "ttf", "otf", "woff", "woff2", "eot",
    "db", "sqlite", "bin", "dat", "lock"
)

fun isBinaryPath(path: String): Boolean {
    val ext = path.substringAfterLast('.', "").lowercase()
    return ext in binaryExtensions
}
