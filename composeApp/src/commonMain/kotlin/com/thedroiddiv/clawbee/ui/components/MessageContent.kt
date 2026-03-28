package com.thedroiddiv.clawbee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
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

@Composable
fun MessageContent(content: String, modifier: Modifier = Modifier) {
    val blocks = parseMessageBlocks(content)
    Column(modifier = modifier, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is ContentBlock.Prose -> Text(
                    text = block.text,
                    style = MaterialTheme.typography.bodyMedium,
                )
                is ContentBlock.Code -> CodeBlock(code = block.code, language = block.language)
            }
        }
    }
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
