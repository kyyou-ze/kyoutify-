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
        assertFalse(parsed.hasEnhancedWords)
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
    fun parsesEnhancedLrcWordTimestampsAndMetadataCorrectly() {
        val enhancedLrc = """
            [id: gsg1s68a]
            [ar: YOASOBI]
            [al: THE BOOK]
            [ti: Yoru ni kakeru]
            [length: 04:18]

            [00:00.88]沈<00:01.30>む<00:01.78>ように<00:02.47>溶けて<00:03.20>ゆく<00:03.58>よう<00:04.06>に
            [00:08.26]二<00:08.75>人<00:09.13>だけの<00:09.84>空<00:10.34>が広が<00:11.23>る<00:11.78>夜<00:12.18>に
            [00:14.22]
            [00:30.81]さよなら<00:32.06>だけだ<00:32.77>った
        """.trimIndent()

        val parsed = LrcParser.parse(enhancedLrc, LyricsSource.LOCAL_SIDECAR)

        assertTrue(parsed.isSynced)
        assertTrue(parsed.hasEnhancedWords)
        assertEquals("gsg1s68a", parsed.metadata.id)
        assertEquals("YOASOBI", parsed.metadata.artist)
        assertEquals("THE BOOK", parsed.metadata.album)
        assertEquals("Yoru ni kakeru", parsed.metadata.title)
        assertEquals("04:18", parsed.metadata.length)
        assertEquals(4, parsed.lines.size)

        val firstLine = parsed.lines[0]
        assertEquals(880L, firstLine.timestampMs)
        assertEquals("沈むように溶けてゆくように", firstLine.text)
        assertEquals(7, firstLine.segments.size)
        assertEquals("沈", firstLine.segments[0].text)
        assertEquals(880L, firstLine.segments[0].startTimeMs)
        assertEquals(1300L, firstLine.segments[0].endTimeMs)
        assertEquals("む", firstLine.segments[1].text)
        assertEquals(1300L, firstLine.segments[1].startTimeMs)
        assertEquals("に", firstLine.segments[6].text)
        assertEquals(4060L, firstLine.segments[6].startTimeMs)
        assertEquals(8260L, firstLine.segments[6].endTimeMs)

        // Word-level lookup within line 0
        assertEquals(0, firstLine.activeSegmentIndex(950L))
        assertEquals(1, firstLine.activeSegmentIndex(1350L))
        assertEquals(3, firstLine.activeSegmentIndex(2600L))
        assertEquals(6, firstLine.activeSegmentIndex(4500L))

        // Instrumental pause line
        assertTrue(parsed.lines[2].isInstrumental)
        assertEquals(2, parsed.activeLineIndex(15_000L))
        assertEquals(3, parsed.activeLineIndex(31_000L))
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

    @Test
    fun parsesDualLanguageLyricsWithPipeAndSameTimestampAndAppliesOffset() {
        val dualLrc = """
            [00:10.00]夜に駆ける || Berlari menuju malam
            [00:20.00]君と二人で
            [00:20.00]Berdua bersamamu
        """.trimIndent()

        val parsed = LrcParser.parse(dualLrc, LyricsSource.USER_SAVED, userOffsetMs = 500L)
        assertTrue(parsed.hasDualLanguage)
        assertEquals(2, parsed.lines.size)
        assertEquals("夜に駆ける", parsed.lines[0].text)
        assertEquals("Berlari menuju malam", parsed.lines[0].secondaryText)
        assertEquals("君と二人で", parsed.lines[1].text)
        assertEquals("Berdua bersamamu", parsed.lines[1].secondaryText)

        // +500ms offset delays line activation
        assertEquals(-1, parsed.activeLineIndex(10_200L))
        assertEquals(0, parsed.activeLineIndex(10_600L))
    }
}
