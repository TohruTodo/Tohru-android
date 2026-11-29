package io.github.tohrutodo.tohru.task

import java.text.Normalizer
import java.util.Locale

// Canonical text rules shared by the title parser and the filesystem layout.
// The grammar itself lives in TaskParser; this object only normalizes values.
object TaskName {
    private val nonSlug = Regex("""[^\p{L}\p{M}\p{N}]+""")
    private val invalidTopic = Regex("""[^\p{L}\p{M}\p{N} _-]+""")
    private val whitespace = Regex("""\s+""")

    fun nfc(raw: String): String = Normalizer.normalize(raw, Normalizer.Form.NFC)

    fun normalize(raw: String): String = nfc(raw).lowercase(Locale.ROOT)

    // Group text as stored in ParsedTitle: underscores stand for spaces.
    fun group(raw: String?): String? {
        val normalized = normalize(raw?.trim().orEmpty())
        if (normalized.isEmpty()) return null
        return normalized
            .replace('_', ' ')
            .replace(whitespace, " ")
            .trim()
            .ifEmpty { null }
    }

    // Group text as written in a title or folder segment.
    fun encodeGroup(raw: String?): String? {
        val normalized = normalize(raw?.trim().orEmpty())
        if (normalized.isEmpty()) return null
        return normalized
            .replace(nonSlug, "_")
            .trim('_')
            .ifEmpty { null }
    }

    fun topic(raw: String?): String? {
        val normalized = normalize(raw?.trim().orEmpty())
        if (normalized.isEmpty()) return null
        return normalized
            .replace(invalidTopic, "")
            .replace(whitespace, " ")
            .trim()
            .ifEmpty { null }
    }

    fun slug(raw: String): String =
        normalize(raw)
            .replace(nonSlug, "_")
            .trim('_')
            .take(48)
            .trim('_')
            .ifEmpty { "task" }
}
