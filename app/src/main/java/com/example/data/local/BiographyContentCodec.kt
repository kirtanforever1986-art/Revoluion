package com.example.data.local

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class BiographyBlockType {
    SUBHEADING,
    PARAGRAPH
}

@Immutable
data class BiographyBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BiographyBlockType,
    val text: String
)

object BiographyContentCodec {

    fun parse(rawContent: String): List<BiographyBlock> {
        val normalized = rawContent.replace("\r\n", "\n").trim()
        if (normalized.isEmpty()) return emptyList()

        val result = mutableListOf<BiographyBlock>()
        val paragraphLines = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraphLines.isNotEmpty()) {
                val joined = paragraphLines.joinToString("\n").trim()
                if (joined.isNotEmpty()) {
                    result += BiographyBlock(
                        id = "blk_${result.size}_${joined.hashCode()}",
                        type = BiographyBlockType.PARAGRAPH,
                        text = joined
                    )
                }
                paragraphLines.clear()
            }
        }

        normalized.split("\n").forEach { rawLine ->
            val trimmed = rawLine.trim()
            when {
                trimmed.isEmpty() -> flushParagraph()
                trimmed.startsWith("#") -> {
                    flushParagraph()
                    val headingText = trimmed.trimStart('#').trim()
                    if (headingText.isNotEmpty()) {
                        result += BiographyBlock(
                            id = "blk_${result.size}_${headingText.hashCode()}",
                            type = BiographyBlockType.SUBHEADING,
                            text = headingText
                        )
                    }
                }
                else -> paragraphLines += trimmed
            }
        }
        flushParagraph()
        return result
    }

    fun serialize(blocks: List<BiographyBlock>): String {
        return blocks
            .asSequence()
            .mapNotNull { block ->
                val cleaned = block.text
                    .replace("\r\n", "\n")
                    .replace(Regex("\n{2,}"), "\n")
                    .trim()
                if (cleaned.isEmpty()) {
                    null
                } else {
                    when (block.type) {
                        BiographyBlockType.SUBHEADING -> "# ${cleaned.replace("\n", " ")}"
                        BiographyBlockType.PARAGRAPH -> cleaned
                    }
                }
            }
            .joinToString(separator = "\n\n")
    }

    fun moveBlock(
        blocks: List<BiographyBlock>,
        index: Int,
        direction: Int
    ): List<BiographyBlock> {
        val targetIndex = index + direction
        if (index !in blocks.indices || targetIndex !in blocks.indices) return blocks
        val mutable = blocks.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(targetIndex, item)
        return mutable
    }
}
