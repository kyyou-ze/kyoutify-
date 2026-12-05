package com.example

import com.example.model.LrcParser
import com.example.model.LyricsRomanizer
import com.example.model.LyricsScriptHint
import com.example.model.LyricsSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsRomanizerTest {

    @Test
    fun romanizesJapaneseHiraganaAndKatakanaLine() {
        val line = "アイドルみたいに輝いて"
        assertTrue(LyricsRomanizer.needsRomanization(line))
        val romaji = LyricsRomanizer.romanize(line, LyricsScriptHint.JAPANESE)
        assertNotNull(romaji)
        val lower = romaji!!.lowercase()
        assertTrue("Expected katakana aidoru in: $romaji", lower.contains("aidoru"))
        assertTrue("Expected mitai in: $romaji", lower.contains("mitai"))
        assertTrue("Expected kagayaite in: $romaji", lower.contains("kagayaite"))
    }

    @Test
    fun romanizesJapaneseMixedKanjiAndKanaWithNaturalOkuriganaAndParticles() {
        val line1 = "君の笑顔と未来を信じてる"
        val romaji1 = LyricsRomanizer.romanize(line1, LyricsScriptHint.JAPANESE)!!
        assertTrue("Expected kimi in: $romaji1", romaji1.contains("kimi"))
        assertTrue("Expected egao in: $romaji1", romaji1.contains("egao"))
        assertTrue("Expected mirai in: $romaji1", romaji1.contains("mirai"))
        assertTrue("Expected shinjiteru in: $romaji1", romaji1.contains("shinjiteru"))

        val yoru = LyricsRomanizer.romanize("夜に駆ける", LyricsScriptHint.JAPANESE)!!
        assertTrue("Expected yoru ni kakeru in: $yoru", yoru.contains("yoru ni kakeru"))

        val waratte = LyricsRomanizer.romanize("君は笑って", LyricsScriptHint.JAPANESE)!!
        assertTrue("Expected kimi wa waratte in: $waratte", waratte.contains("kimi wa") && waratte.contains("waratte"))
    }

    @Test
    fun distinguishesJapaneseKanjiOnlyLinesFromChineseInsideJapaneseLyrics() {
        val mixedJapaneseLrc = """
            [00:05.00]アイドルの夜に
            [00:10.00]永遠の世界
            [00:15.00]奇跡の瞬間
        """.trimIndent()
        assertEquals(LyricsScriptHint.JAPANESE, LyricsRomanizer.detectSongScript(mixedJapaneseLrc))
        val parsed = LrcParser.parse(mixedJapaneseLrc, LyricsSource.REMOTE_LRCLIB)
        val pureKanjiLineSec = parsed.lines[1].secondaryText?.lowercase().orEmpty()
        assertTrue("Kanji-only line inside JP song must be Romaji eien/sekai: $pureKanjiLineSec", pureKanjiLineSec.contains("eien") && pureKanjiLineSec.contains("sekai"))
        assertFalse("Must not output Chinese Pinyin shijie/yongyuan: $pureKanjiLineSec", pureKanjiLineSec.contains("shijie") || pureKanjiLineSec.contains("yong"))
    }

    @Test
    fun detectsChineseLyricsWithoutKanaAsChinese() {
        val chineseLrc = """
            [00:05.00]我在你的世界里看着你
            [00:10.00]我们说好永远不分开
        """.trimIndent()
        assertEquals(LyricsScriptHint.CHINESE, LyricsRomanizer.detectSongScript(chineseLrc))
    }

    @Test
    fun romanizesKoreanHangul() {
        val line = "사랑해요"
        val romaji = LyricsRomanizer.romanize(line)
        assertEquals("saranghaeyo", romaji)
    }

    @Test
    fun leavesPureLatinTextUntouched() {
        val line = "Hello darkness my old friend"
        assertFalse(LyricsRomanizer.needsRomanization(line))
        assertNull(LyricsRomanizer.romanize(line))
    }

    @Test
    fun lrcParserAutoPopulatesSecondaryTextForJapaneseSyncedLyrics() {
        val raw = """
            [00:12.00]夢の中で会おう
            [00:16.50]ありがとう || Thank you
        """.trimIndent()
        val parsed = LrcParser.parse(raw, LyricsSource.REMOTE_LRCLIB)
        assertTrue(parsed.hasDualLanguage)
        assertEquals(2, parsed.lines.size)
        assertNotNull(parsed.lines[0].secondaryText)
        assertTrue(parsed.lines[0].secondaryText!!.lowercase().contains("yume"))
        // Existing explicit translation after || must not be overwritten
        assertEquals("Thank you", parsed.lines[1].secondaryText)
    }

    @Test
    fun romanizesDiverseJapaneseSongKanjiAndIterationMarksWithoutLeavingRawKanji() {
        val songLines = listOf(
            "無敵の笑顔で荒らすメディア",
            "完璧で究極のアイドル",
            "沈むように溶けてゆくように",
            "夜空に浮かぶ流星群",
            "日々を重ねて輝く星々"
        )
        val fullLrc = songLines.joinToString("\n")
        assertEquals(LyricsScriptHint.JAPANESE, LyricsRomanizer.detectSongScript(fullLrc))

        for (line in songLines) {
            val romaji = LyricsRomanizer.romanize(line, LyricsScriptHint.JAPANESE)
            assertNotNull("Expected romaji for $line", romaji)
            val hasRawCjk = romaji!!.any { LyricsRomanizer.isCjkIdeograph(it) || it == '々' }
            assertFalse("Raw Kanji leaked into Romaji '$romaji' from '$line'", hasRawCjk)
        }

        val muteki = LyricsRomanizer.romanize(songLines[0], LyricsScriptHint.JAPANESE)!!.lowercase()
        assertTrue("Expected muteki/egao/arasu in: $muteki", muteki.contains("muteki") && muteki.contains("egao"))

        val hibi = LyricsRomanizer.romanize(songLines[4], LyricsScriptHint.JAPANESE)!!.lowercase()
        assertTrue("Expected hibi/hoshiboshi in: $hibi", hibi.contains("hibi") || hibi.contains("kasanete"))
    }
}
