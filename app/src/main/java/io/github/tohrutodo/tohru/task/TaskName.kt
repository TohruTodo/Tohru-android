package io.github.tohrutodo.tohru.task

import java.text.Normalizer
import java.util.Locale

// Canonical text rules shared by the title parser and the filesystem layout.
// The grammar itself lives in TaskParser; this object normalizes values with
// the Unicode rules in the task format contract.
object TaskName {
    private const val SLUG_LIMIT = 48

    fun nfc(raw: String): String = Normalizer.normalize(raw, Normalizer.Form.NFC)

    // Unicode 16.0 default lowercase, without locale tailoring.
    fun lower(raw: String): String = raw.lowercase(Locale.ROOT)

    fun normalize(raw: String): String = lower(nfc(raw))

    fun isWhiteSpace(codePoint: Int): Boolean = when (codePoint) {
        0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x20, 0x85, 0xA0, 0x1680,
        0x2028, 0x2029, 0x202F, 0x205F, 0x3000 -> true
        in 0x2000..0x200A -> true
        else -> false
    }

    private val letterMarkNumberTypes = setOf(
        Character.UPPERCASE_LETTER.toInt(),
        Character.LOWERCASE_LETTER.toInt(),
        Character.TITLECASE_LETTER.toInt(),
        Character.MODIFIER_LETTER.toInt(),
        Character.OTHER_LETTER.toInt(),
        Character.NON_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.DECIMAL_DIGIT_NUMBER.toInt(),
        Character.LETTER_NUMBER.toInt(),
        Character.OTHER_NUMBER.toInt(),
    )

    fun isLetterMarkNumber(codePoint: Int): Boolean =
        Character.getType(codePoint) in letterMarkNumberTypes

    // Removes White_Space from both ends.
    fun trim(value: String): String = trimEnd(trimStart(value))

    fun trimStart(value: String): String {
        var start = 0
        while (start < value.length && isWhiteSpace(value[start].code)) start++
        return value.substring(start)
    }

    fun trimEnd(value: String): String {
        var end = value.length
        while (end > 0 && isWhiteSpace(value[end - 1].code)) end--
        return value.substring(0, end)
    }

    // Replaces each White_Space run with one space and trims the ends.
    fun collapse(value: String): String {
        val out = StringBuilder(value.length)
        var pendingSpace = false
        value.forEach { char ->
            if (isWhiteSpace(char.code)) {
                pendingSpace = out.isNotEmpty()
            } else {
                if (pendingSpace) out.append(' ')
                pendingSpace = false
                out.append(char)
            }
        }
        return out.toString()
    }

    // Group text as stored in ParsedTitle: underscores stand for spaces.
    fun group(raw: String?): String? {
        val normalized = normalize(TaskName.trim(raw.orEmpty()))
        if (normalized.isEmpty()) return null
        return collapse(normalized.replace('_', ' ')).ifEmpty { null }
    }

    // Group text as written in a title or folder segment.
    fun encodeGroup(raw: String?): String? {
        val normalized = normalize(TaskName.trim(raw.orEmpty()))
        if (normalized.isEmpty()) return null
        return slugRuns(normalized).ifEmpty { null }
    }

    fun topic(raw: String?): String? {
        val normalized = normalize(TaskName.trim(raw.orEmpty()))
        if (normalized.isEmpty()) return null
        val kept = StringBuilder(normalized.length)
        normalized.codePoints().forEach { codePoint ->
            when {
                isLetterMarkNumber(codePoint) -> kept.appendCodePoint(codePoint)
                isWhiteSpace(codePoint) -> kept.append(' ')
                codePoint == '_'.code || codePoint == '-'.code -> kept.appendCodePoint(codePoint)
            }
        }
        return collapse(kept.toString()).ifEmpty { null }
    }

    // Prefix text in config and settings.
    fun prefix(raw: String): String? =
        collapse(normalize(raw)).ifEmpty { null }

    fun slug(raw: String): String {
        val runs = slugRuns(normalize(raw))
        val truncated = takeCodePoints(runs, SLUG_LIMIT).trim('_')
        return truncated.ifEmpty { "task" }
    }

    fun compareCodePoints(left: String, right: String): Int {
        var leftIndex = 0
        var rightIndex = 0
        while (leftIndex < left.length && rightIndex < right.length) {
            val leftPoint = left.codePointAt(leftIndex)
            val rightPoint = right.codePointAt(rightIndex)
            if (leftPoint != rightPoint) return leftPoint.compareTo(rightPoint)
            leftIndex += Character.charCount(leftPoint)
            rightIndex += Character.charCount(rightPoint)
        }
        return when {
            leftIndex < left.length -> 1
            rightIndex < right.length -> -1
            else -> 0
        }
    }

    private fun slugRuns(value: String): String {
        val out = StringBuilder(value.length)
        value.codePoints().forEach { codePoint ->
            if (isLetterMarkNumber(codePoint)) {
                out.appendCodePoint(codePoint)
            } else if (out.isEmpty() || out.last() != '_') {
                out.append('_')
            }
        }
        return out.toString().trim('_')
    }

    private fun takeCodePoints(value: String, limit: Int): String {
        var index = 0
        var taken = 0
        while (index < value.length && taken < limit) {
            index += Character.charCount(value.codePointAt(index))
            taken++
        }
        return value.substring(0, index)
    }
}
