package io.github.tohrutodo.tohru.backup

import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.tohrutodo.tohru.AppLanguage
import io.github.tohrutodo.tohru.sync.SyncSettings
import io.github.tohrutodo.tohru.ui.ThemeMode

// User-visible configuration without credentials or device-specific paths.
data class SettingsBackup(
    val schemaVersion: Int = CURRENT_VERSION,
    val remote: String = "",
    val username: String = "",
    val branch: String = "",
    val authorName: String = "",
    val authorEmail: String = "",
    val inboxPrefixes: String = "",
    val notePrefixes: String = "",
    val keepOverlay: Boolean = false,
    val recoveryKeep: Int = 20,
    val gcEnabled: Boolean = true,
    val gcIntervalDays: Int = 7,
    val exportKeep: Int = 2,
    val themeMode: String = "system",
    val dynamic: Boolean = true,
    val haptics: Boolean = true,
    val language: String = "system",
) {
    fun encode(): String = buildString {
        append("{\n")
        val fields = listOf(
            "schemaVersion" to schemaVersion.toString(),
            "remote" to Json.quote(remote),
            "username" to Json.quote(username),
            "branch" to Json.quote(branch),
            "authorName" to Json.quote(authorName),
            "authorEmail" to Json.quote(authorEmail),
            "inboxPrefixes" to Json.quote(inboxPrefixes),
            "notePrefixes" to Json.quote(notePrefixes),
            "keepOverlay" to keepOverlay.toString(),
            "recoveryKeep" to recoveryKeep.toString(),
            "gcEnabled" to gcEnabled.toString(),
            "gcIntervalDays" to gcIntervalDays.toString(),
            "exportKeep" to exportKeep.toString(),
            "themeMode" to Json.quote(themeMode),
            "dynamic" to dynamic.toString(),
            "haptics" to haptics.toString(),
            "language" to Json.quote(language),
        )
        fields.forEachIndexed { index, (key, value) ->
            append("  \"").append(key).append("\": ").append(value)
            if (index != fields.lastIndex) append(',')
            append('\n')
        }
        append("}\n")
    }

    fun writeTo(prefs: SharedPreferences) {
        prefs.edit {
            putString(SyncSettings.KEY_REMOTE, remote.trim())
            putString(SyncSettings.KEY_USER, username.trim())
            putString(SyncSettings.KEY_BRANCH, branch.trim())
            putString(
                SyncSettings.KEY_AUTHOR_NAME,
                authorName.trim().ifBlank { SyncSettings.DEFAULT_AUTHOR_NAME },
            )
            putString(
                SyncSettings.KEY_AUTHOR_EMAIL,
                authorEmail.trim().ifBlank { SyncSettings.DEFAULT_AUTHOR_EMAIL },
            )
            putString(SyncSettings.KEY_INBOX_PREFIXES, inboxPrefixes)
            putString(SyncSettings.KEY_NOTE_PREFIXES, notePrefixes)
            putBoolean(SyncSettings.KEY_KEEP_OVERLAY, keepOverlay)
            putInt(SyncSettings.KEY_RECOVERY_KEEP, recoveryKeep.coerceAtLeast(1))
            putBoolean(SyncSettings.KEY_GC_ENABLED, gcEnabled)
            putInt(SyncSettings.KEY_GC_DAYS, gcIntervalDays.coerceAtLeast(1))
            putInt(SyncSettings.KEY_EXPORT_KEEP, exportKeep.coerceAtLeast(1))
            putString(ThemeMode.KEY, themeMode)
            putBoolean("dynamic", dynamic)
            putBoolean("haptics", haptics)
            putString(AppLanguage.KEY, language)
        }
    }

    companion object {
        const val CURRENT_VERSION = 1
        const val FILE_NAME = "tohru-settings.json"

        fun decode(text: String): SettingsBackup? {
            val fields = Json.parseObject(text) ?: return null
            val version = (fields["schemaVersion"] as? Json.Num)?.value?.toInt() ?: return null
            if (version !in 1..CURRENT_VERSION) return null
            val defaults = SettingsBackup()
            return SettingsBackup(
                schemaVersion = version,
                remote = fields.string("remote", defaults.remote),
                username = fields.string("username", defaults.username),
                branch = fields.string("branch", defaults.branch),
                authorName = fields.string("authorName", defaults.authorName),
                authorEmail = fields.string("authorEmail", defaults.authorEmail),
                inboxPrefixes = fields.string("inboxPrefixes", defaults.inboxPrefixes),
                notePrefixes = fields.string("notePrefixes", defaults.notePrefixes),
                keepOverlay = fields.bool("keepOverlay", defaults.keepOverlay),
                recoveryKeep = fields.int("recoveryKeep", defaults.recoveryKeep).coerceAtLeast(1),
                gcEnabled = fields.bool("gcEnabled", defaults.gcEnabled),
                gcIntervalDays = fields.int("gcIntervalDays", defaults.gcIntervalDays).coerceAtLeast(1),
                exportKeep = fields.int("exportKeep", defaults.exportKeep).coerceAtLeast(1),
                themeMode = fields.string("themeMode", defaults.themeMode),
                dynamic = fields.bool("dynamic", defaults.dynamic),
                haptics = fields.bool("haptics", defaults.haptics),
                language = fields.string("language", defaults.language),
            )
        }

        private fun Map<String, Json.Atom>.string(key: String, fallback: String): String =
            (this[key] as? Json.Str)?.value ?: fallback

        private fun Map<String, Json.Atom>.bool(key: String, fallback: Boolean): Boolean =
            (this[key] as? Json.Bool)?.value ?: fallback

        private fun Map<String, Json.Atom>.int(key: String, fallback: Int): Int =
            (this[key] as? Json.Num)?.value?.toInt() ?: fallback
    }
}

// Flat JSON reader/writer for the backup file. The app owns the format, so
// only objects of strings, numbers and booleans need to be understood.
internal object Json {
    sealed interface Atom
    data class Str(val value: String) : Atom
    data class Num(val value: Long) : Atom
    data class Bool(val value: Boolean) : Atom

    fun quote(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (char < ' ') {
                    append("\\u").append(char.code.toString(16).padStart(4, '0'))
                } else {
                    append(char)
                }
            }
        }
        append('"')
    }

    fun parseObject(text: String): Map<String, Atom>? {
        val document = runCatching { Parser(text).document() }.getOrNull() as? Map<*, *>
            ?: return null
        val result = linkedMapOf<String, Atom>()
        for ((key, value) in document) {
            if (key !is String || value !is Atom) return null
            result[key] = value
        }
        return result
    }

    private class Parser(private val text: String) {
        private var index = 0

        fun document(): Any? {
            val value = value()
            skipWhitespace()
            return value.takeIf { index == text.length }
        }

        private fun value(): Any? {
            skipWhitespace()
            if (index >= text.length) error("unexpected end")
            return when (text[index]) {
                '{' -> obj()
                '"' -> Str(str())
                't' -> Bool(literal("true", true))
                'f' -> Bool(literal("false", false))
                else -> num()
            }
        }

        private fun obj(): Map<String, Any?> {
            expect('{')
            val result = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                index++
                return result
            }
            while (true) {
                skipWhitespace()
                val key = str()
                skipWhitespace()
                expect(':')
                result[key] = value()
                skipWhitespace()
                when {
                    peek('}') -> {
                        index++
                        return result
                    }
                    peek(',') -> index++
                    else -> error("expected , or }")
                }
            }
        }

        private fun str(): String {
            expect('"')
            val out = StringBuilder()
            while (index < text.length) {
                val char = text[index++]
                when (char) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (index >= text.length) error("unterminated escape")
                        when (val escaped = text[index++]) {
                            '"', '\\', '/' -> out.append(escaped)
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (index + 4 > text.length) error("short unicode escape")
                                val code = text.substring(index, index + 4).toInt(16)
                                index += 4
                                out.append(code.toChar())
                            }
                            else -> error("invalid escape")
                        }
                    }
                    else -> out.append(char)
                }
            }
            error("unterminated string")
        }

        private fun num(): Num {
            val start = index
            if (peek('-')) index++
            while (index < text.length && text[index].isDigit()) index++
            if (start == index) error("expected value")
            return Num(text.substring(start, index).toLong())
        }

        private fun literal(word: String, result: Boolean): Boolean {
            if (!text.startsWith(word, index)) error("invalid literal")
            index += word.length
            return result
        }

        private fun expect(char: Char) {
            skipWhitespace()
            if (index >= text.length || text[index] != char) error("expected $char")
            index++
        }

        private fun peek(char: Char): Boolean = index < text.length && text[index] == char

        private fun skipWhitespace() {
            while (index < text.length && text[index].isWhitespace()) index++
        }
    }
}
