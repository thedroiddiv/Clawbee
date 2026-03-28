package com.thedroiddiv.clawbee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

sealed class ContentBlock {
    data class Prose(val text: String) : ContentBlock()
    data class Code(val code: String, val language: String) : ContentBlock()
}

fun parseMessageBlocks(content: String): List<ContentBlock> {
    val blocks = mutableListOf<ContentBlock>()
    val codeBlockRegex = Regex("```(\\w*)\\n?([\\s\\S]*?)```", RegexOption.MULTILINE)
    var lastEnd = 0

    codeBlockRegex.findAll(content).forEach { match ->
        val start = match.range.first
        if (start > lastEnd) {
            val prose = content.substring(lastEnd, start).trim()
            if (prose.isNotEmpty()) blocks.add(ContentBlock.Prose(prose))
        }
        blocks.add(ContentBlock.Code(
            code = match.groupValues[2].trimEnd(),
            language = match.groupValues[1].ifBlank { "text" }
        ))
        lastEnd = match.range.last + 1
    }

    if (lastEnd < content.length) {
        val remaining = content.substring(lastEnd).trim()
        if (remaining.isNotEmpty()) blocks.add(ContentBlock.Prose(remaining))
    }

    return blocks.ifEmpty { listOf(ContentBlock.Prose(content)) }
}

// Matches `path/to/file.ext` inside backticks within prose text
private val inlineFileRefPattern = Regex("`([\\w./\\-]+\\.[a-zA-Z]{1,8})`")

@Composable
fun MessageContent(
    content: String,
    modifier: Modifier = Modifier,
    onFileClick: ((String) -> Unit)? = null,
) {
    val blocks = parseMessageBlocks(content)
    Column(modifier = modifier, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is ContentBlock.Prose -> ProseText(block.text, onFileClick)
                is ContentBlock.Code -> CodeBlock(code = block.code, language = block.language)
            }
        }
    }
}

@Composable
private fun ProseText(text: String, onFileClick: ((String) -> Unit)?) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val bodyStyle = MaterialTheme.typography.bodyMedium

    if (onFileClick == null || !text.contains('`')) {
        Text(text = text, style = bodyStyle)
        return
    }

    val segments = remember(text) {
        val result = mutableListOf<Pair<String, Boolean>>() // text to isFileRef
        var last = 0
        inlineFileRefPattern.findAll(text).forEach { match ->
            if (match.range.first > last) {
                result.add(text.substring(last, match.range.first) to false)
            }
            result.add(match.groupValues[1] to true)
            last = match.range.last + 1
        }
        if (last < text.length) result.add(text.substring(last) to false)
        result
    }

    if (segments.none { it.second }) {
        Text(text = text, style = bodyStyle)
        return
    }

    val annotated = remember(segments, primaryColor) {
        buildAnnotatedString {
            segments.forEach { (segment, isRef) ->
                if (isRef) {
                    pushStringAnnotation("FILE", segment)
                    withStyle(SpanStyle(color = primaryColor, fontFamily = FontFamily.Monospace)) {
                        append(segment)
                    }
                    pop()
                } else {
                    append(segment)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    ClickableText(
        text = annotated,
        style = bodyStyle,
        onClick = { offset ->
            annotated.getStringAnnotations("FILE", offset, offset)
                .firstOrNull()?.let { onFileClick(it.item) }
        }
    )
}

@Composable
private fun CodeBlock(code: String, language: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp)
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.horizontalScroll(rememberScrollState())
        )
    }
}
