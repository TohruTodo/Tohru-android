package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.backup.SettingsBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsBackupTest {
    @Test
    fun roundTripKeepsEveryField() {
        val backup = SettingsBackup(
            remote = "ssh://git@example.com/tohru.git",
            username = "user",
            branch = "work",
            authorName = "Tohru \"author\"",
            authorEmail = "user@example.com",
            inboxPrefixes = "inbox, later",
            notePrefixes = "note",
            keepOverlay = true,
            recoveryKeep = 5,
            gcEnabled = false,
            gcIntervalDays = 3,
            exportKeep = 1,
            themeMode = "dark",
            dynamic = false,
            haptics = false,
            language = "vi",
        )

        val decoded = SettingsBackup.decode(backup.encode())

        assertEquals(backup, decoded)
    }

    @Test
    fun escapesNewlinesAndQuotes() {
        val backup = SettingsBackup(
            remote = "https://example.com/a\"b",
            authorName = "line\nbreak",
        )
        assertEquals(backup, SettingsBackup.decode(backup.encode()))
    }

    @Test
    fun unknownKeysAreIgnoredAndMissingOnesUseDefaults() {
        val decoded = SettingsBackup.decode(
            """
            {
              "schemaVersion": 1,
              "remote": "https://example.com/repo",
              "future": "ignored"
            }
            """.trimIndent(),
        )

        assertEquals("https://example.com/repo", decoded?.remote)
        assertEquals(SettingsBackup().recoveryKeep, decoded?.recoveryKeep)
        assertEquals(SettingsBackup().language, decoded?.language)
    }

    @Test
    fun invalidPayloadsAreRejected() {
        assertNull(SettingsBackup.decode(""))
        assertNull(SettingsBackup.decode("[]"))
        assertNull(SettingsBackup.decode("""{"remote":"x"}"""))
        assertNull(SettingsBackup.decode("""{"schemaVersion":2}"""))
        assertNull(SettingsBackup.decode("""{"schemaVersion":1,}"""))
        assertNull(SettingsBackup.decode("""{"schemaVersion":1} trailing"""))
        assertNull(SettingsBackup.decode("""{"schemaVersion":"1"}"""))
    }

    @Test
    fun numericBoundsAreClamped() {
        val decoded = SettingsBackup.decode(
            """
            {
              "schemaVersion": 1,
              "recoveryKeep": 0,
              "gcIntervalDays": -2,
              "exportKeep": 0
            }
            """.trimIndent(),
        )

        assertEquals(1, decoded?.recoveryKeep)
        assertEquals(1, decoded?.gcIntervalDays)
        assertEquals(1, decoded?.exportKeep)
    }
}
