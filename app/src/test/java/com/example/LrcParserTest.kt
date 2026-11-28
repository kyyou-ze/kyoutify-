package com.example

import com.example.model.LrcParser
import com.example.model.LyricsSource
import com.example.model.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parsesSyncedLrcWithMultipleTimestampsAndFindsActiveLine() {
        val sampleLrc = """
            [ti:Senja Tenang]
            [ar:Kyoutify]
            [00:10.50]Angin sore menyapa pelan
            [00:25.00][01:05.25]Melodi lembut menemani malam
            [00:40.100]Langkah kaki mereda
        """.trimIndent()

        val parsed = LrcParser.parse(sampleLrc, LyricsSource.USER_SAVED)

        assertTrue(parsed.isSynced)
        assertEquals(4, parsed.lines.size)
        assertEquals(10_500L, parsed.lines[0].timestampMs)
        assertEquals("Angin sore menyapa pelan", parsed.lines[0].text)
        assertEquals(25_000L, parsed.lines[1].timestampMs)
        assertEquals(40_100L, parsed.lines[2].timestampMs)
        assertEquals(65_250L, parsed.lines[3].timestampMs)

        assertEquals(-1, parsed.activeLineIndex(5_000L))
        assertEquals(0, parsed.activeLineIndex(12_000L))
        assertEquals(1, parsed.activeLineIndex(25_000L))
        assertEquals(3, parsed.activeLineIndex(70_000L))
    }

    @Test
    fun parsesPlainTextLyricsAsUnsynced() {
        val plain = "Baris pertama\nBaris kedua"
        val parsed = LrcParser.parse(plain, LyricsSource.USER_SAVED)

        assertFalse(parsed.isSynced)
        assertEquals(2, parsed.lines.size)
        assertEquals(-1, parsed.activeLineIndex(10_000L))
    }

    @Test
    fun formatsDurationAndLrcTimestampCorrectly() {
        assertEquals("3:05", formatDuration(185_000L))
        assertEquals("[01:23.45]", LrcParser.formatTimestamp(83_450L))
    }
}
