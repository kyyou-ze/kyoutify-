package com.example.model

import java.text.Normalizer

enum class LyricsScriptHint {
    AUTO,
    JAPANESE,
    CHINESE,
    KOREAN
}

/**
 * Transliterator lirik otomatis menuju aksara Latin yang membedakan
 * Kanji Jepang (Romaji Hepburn via tabel Joyo+lirik lengkap) dan Hanzi Cina (Pinyin via ICU saat benar-benar lagu Cina),
 * serta mendukung Hangul Korea (Revised Romanization) dan Kiril.
 */
object LyricsRomanizer {

    fun needsRomanization(text: String): Boolean {
        for (ch in text) {
            if (isJapaneseKana(ch) || isCjkIdeograph(ch) || isHangul(ch) || isCyrillic(ch) || ch == '々') {
                return true
            }
        }
        return false
    }

    /**
     * Deteksi skrip utama dari keseluruhan lirik lagu agar baris yang kebetulan
     * hanya berisi Kanji dalam lagu Jepang tidak salah dianggap sebagai bahasa Cina.
     */
    fun detectSongScript(fullLyricsText: String): LyricsScriptHint {
        if (fullLyricsText.isBlank()) return LyricsScriptHint.AUTO
        var hasKana = false
        var hasHangul = false
        var cjkCount = 0
        var chineseMarkerHits = 0
        var japaneseMarkerHits = 0

        for (rawCh in fullLyricsText) {
            val ch = JapaneseKanjiTable.normalizeKanji(rawCh)
            when {
                isDistinctiveJapaneseKana(ch) || ch == '々' -> hasKana = true
                isHangul(ch) -> hasHangul = true
                isCjkIdeograph(ch) -> {
                    cjkCount++
                    if (ch in CHINESE_STRONG_MARKERS) chineseMarkerHits++
                    if (ch in JAPANESE_SHINJITAI_MARKERS) japaneseMarkerHits++
                }
            }
        }

        return when {
            hasKana -> LyricsScriptHint.JAPANESE
            hasHangul -> LyricsScriptHint.KOREAN
            cjkCount > 0 && chineseMarkerHits > japaneseMarkerHits -> LyricsScriptHint.CHINESE
            cjkCount > 0 && japaneseMarkerHits > 0 -> LyricsScriptHint.JAPANESE
            cjkCount > 0 -> LyricsScriptHint.CHINESE
            else -> LyricsScriptHint.AUTO
        }
    }

    fun romanize(text: String, scriptHint: LyricsScriptHint = LyricsScriptHint.AUTO): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || !needsRomanization(trimmed)) return null

        val hasKana = trimmed.any { isDistinctiveJapaneseKana(it) || it == '々' }
        val hasHangul = trimmed.any { isHangul(it) }
        val hasCyrillic = trimmed.any { isCyrillic(it) }

        val effectiveScript = when {
            hasKana -> LyricsScriptHint.JAPANESE
            scriptHint != LyricsScriptHint.AUTO -> scriptHint
            hasHangul -> LyricsScriptHint.KOREAN
            isLikelyChineseLine(trimmed) -> LyricsScriptHint.CHINESE
            trimmed.any { isCjkIdeograph(it) } -> {
                if (trimmed.any { JapaneseKanjiTable.normalizeKanji(it) in JAPANESE_SHINJITAI_MARKERS } ||
                    matchJapaneseCompoundOrStem(trimmed, trimmed.indexOfFirst { isCjkIdeograph(it) }) != null
                ) {
                    LyricsScriptHint.JAPANESE
                } else {
                    LyricsScriptHint.CHINESE
                }
            }
            else -> LyricsScriptHint.AUTO
        }

        val sb = StringBuilder(trimmed.length * 2)
        var i = 0
        var openStemPending = false
        var lastKanjiReading: String? = null

        while (i < trimmed.length) {
            val rawCh = trimmed[i]
            val ch = JapaneseKanjiTable.normalizeKanji(rawCh)
            when {
                isJapaneseKana(ch) -> {
                    val consumed = appendKanaToken(
                        source = trimmed,
                        startIndex = i,
                        sb = sb,
                        joinToPreviousStem = openStemPending
                    )
                    openStemPending = false
                    lastKanjiReading = null
                    i += consumed
                }
                ch == '々' -> {
                    val repeated = lastKanjiReading?.let { applyIterationRendaku(it) }
                    if (!repeated.isNullOrBlank()) {
                        if (effectiveScript == LyricsScriptHint.JAPANESE && openStemPending) {
                            sb.append(repeated)
                        } else {
                            // Gabung langsung ke pembacaan kata sebelumnya (mis. 星々 -> hoshiboshi, 日々 -> hibi)
                            sb.append(repeated)
                        }
                    }
                    openStemPending = false
                    lastKanjiReading = null
                    i++
                }
                isCjkIdeograph(ch) -> {
                    when (effectiveScript) {
                        LyricsScriptHint.CHINESE -> {
                            val start = i
                            while (i < trimmed.length && isCjkIdeograph(trimmed[i])) i++
                            val chunk = trimmed.substring(start, i)
                            val pinyin = icuTransliterate(chunk)
                            if (!pinyin.isNullOrBlank()) {
                                appendSpacedToken(sb, pinyin)
                            } else {
                                appendSpacedToken(sb, chunk)
                            }
                            openStemPending = false
                            lastKanjiReading = null
                        }
                        LyricsScriptHint.KOREAN -> {
                            i++
                            openStemPending = false
                            lastKanjiReading = null
                        }
                        else -> {
                            // Konteks Jepang: prioritas kamus kata/stem -> pembacaan Kanji tunggal Joyo+lirik.
                            // JANGAN pernah jatuh ke Pinyin Cina.
                            val matchedWord = matchJapaneseCompoundOrStem(trimmed, i)
                            if (matchedWord != null) {
                                val nextAfter = trimmed.getOrNull(i + matchedWord.key.length)
                                val isFollowedByHiragana = nextAfter != null && isHiragana(nextAfter)
                                appendSpacedToken(sb, matchedWord.reading)
                                openStemPending = matchedWord.isOpenStem && isFollowedByHiragana
                                lastKanjiReading = matchedWord.reading
                                i += matchedWord.key.length
                            } else {
                                val prevIsKanji = i > 0 && isCjkIdeograph(trimmed[i - 1])
                                val nextChar = trimmed.getOrNull(i + 1)
                                val nextIsKanji = nextChar != null && isCjkIdeograph(nextChar)
                                val nextIsHiragana = nextChar != null && isHiragana(nextChar)
                                val inCompound = (prevIsKanji || nextIsKanji) && !nextIsHiragana

                                val singleReading = JapaneseKanjiTable.lookupSingleReading(ch, inCompound)
                                if (singleReading != null) {
                                    if (prevIsKanji && sb.isNotEmpty() && sb.last().isLetter()) {
                                        // Gabungkan suku kata majemuk tanpa spasi terputus-putus (mis. 無敵 -> muteki)
                                        sb.append(singleReading)
                                    } else {
                                        appendSpacedToken(sb, singleReading)
                                    }
                                    lastKanjiReading = singleReading
                                } else {
                                    // Hindari menyelipkan aksara Kanji mentah di antara Romaji Latin
                                    lastKanjiReading = null
                                }
                                openStemPending = false
                                i++
                            }
                        }
                    }
                }
                isHangul(ch) -> {
                    val start = i
                    while (i < trimmed.length && isHangul(trimmed[i])) i++
                    val hangulRun = trimmed.substring(start, i)
                    appendSpacedToken(sb, romanizeHangulRun(hangulRun))
                    openStemPending = false
                    lastKanjiReading = null
                }
                isCyrillic(ch) -> {
                    val start = i
                    while (i < trimmed.length && isCyrillic(trimmed[i])) i++
                    val cyrRun = trimmed.substring(start, i)
                    appendSpacedToken(sb, romanizeCyrillicRun(cyrRun))
                    openStemPending = false
                    lastKanjiReading = null
                }
                ch == '　' || ch == '・' -> {
                    if (sb.isNotEmpty() && sb.last() != ' ') sb.append(' ')
                    openStemPending = false
                    lastKanjiReading = null
                    i++
                }
                ch == '、' || ch == '，' -> {
                    sb.append(", ")
                    openStemPending = false
                    lastKanjiReading = null
                    i++
                }
                ch == '。' -> {
                    sb.append(". ")
                    openStemPending = false
                    lastKanjiReading = null
                    i++
                }
                ch == '「' || ch == '」' || ch == '『' || ch == '』' -> {
                    sb.append('"')
                    openStemPending = false
                    lastKanjiReading = null
                    i++
                }
                ch == '〜' || ch == '～' -> {
                    sb.append("~")
                    openStemPending = false
                    lastKanjiReading = null
                    i++
                }
                else -> {
                    if (ch.isLetterOrDigit() && sb.isNotEmpty() && sb.last() != ' ' && !isAsciiPunctOrWordChar(sb.last())) {
                        sb.append(' ')
                    }
                    sb.append(ch)
                    if (!ch.isLetter()) {
                        openStemPending = false
                        lastKanjiReading = null
                    }
                    i++
                }
            }
            if (hasCyrillic && i < trimmed.length && trimmed[i].isWhitespace() && sb.isNotEmpty() && sb.last() != ' ') {
                // Pertahankan spasi alami untuk Kiril
            }
        }

        val cleaned = sb.toString()
            .replace(Regex("""\s+([,.!?;:~"')\]])"""), "$1")
            .replace(Regex("""([(\["])\s+"""), "$1")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()

        if (cleaned.isEmpty() || cleaned == trimmed) return null
        val containsLatin = cleaned.any { it in 'a'..'z' || it in 'A'..'Z' }
        return if (containsLatin) cleaned else null
    }

    private fun applyIterationRendaku(reading: String): String {
        return when {
            reading.startsWith("h") -> "b" + reading.drop(1)
            reading.startsWith("t") && !reading.startsWith("ts") -> "d" + reading.drop(1)
            reading.startsWith("k") -> "g" + reading.drop(1)
            reading.startsWith("s") && !reading.startsWith("sh") -> "z" + reading.drop(1)
            else -> reading
        }
    }

    private fun isLikelyChineseLine(text: String): Boolean {
        var chineseMarkers = 0
        var japaneseMarkers = 0
        for (raw in text) {
            val ch = JapaneseKanjiTable.normalizeKanji(raw)
            if (ch in CHINESE_STRONG_MARKERS) chineseMarkers++
            if (ch in JAPANESE_SHINJITAI_MARKERS) japaneseMarkers++
        }
        return chineseMarkers > 0 && chineseMarkers >= japaneseMarkers
    }

    private fun isAsciiPunctOrWordChar(c: Char): Boolean =
        c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "'-\"(["

    private fun appendSpacedToken(sb: StringBuilder, token: String) {
        val t = token.trim()
        if (t.isEmpty()) return
        if (sb.isNotEmpty()) {
            val prev = sb.last()
            if (prev != ' ' && prev != '"' && prev != '(' && prev != '[') {
                sb.append(' ')
            }
        }
        sb.append(t)
    }

    private fun appendKanaToken(
        source: String,
        startIndex: Int,
        sb: StringBuilder,
        joinToPreviousStem: Boolean
    ): Int {
        val runStart = startIndex
        var idx = startIndex
        while (idx < source.length && isJapaneseKana(source[idx])) {
            idx++
        }
        val kanaRun = source.substring(runStart, idx)

        val romaji = when {
            kanaRun == "は" && !joinToPreviousStem -> "wa"
            kanaRun == "へ" && !joinToPreviousStem -> "e"
            kanaRun == "を" -> "o"
            else -> convertKanaRunToRomaji(kana = kanaRun)
        }

        if (joinToPreviousStem && romaji != "wa" && romaji != "e" && romaji != "o") {
            sb.append(romaji.trim())
        } else {
            appendSpacedToken(sb, romaji)
        }
        return idx - startIndex
    }

    private fun isHiragana(ch: Char): Boolean = ch in '\u3041'..'\u3096'

    private fun convertKanaRunToRomaji(kana: String): String {
        val normalized = buildString(kana.length) {
            for (c in kana) {
                when {
                    c == 'ヶ' || c == 'ヵ' -> append("か")
                    c in '\u30A1'..'\u30F6' -> append((c.code - 0x60).toChar())
                    else -> append(c)
                }
            }
        }

        val out = StringBuilder(normalized.length * 2)
        var i = 0
        while (i < normalized.length) {
            val cur = normalized[i]
            if (cur == 'っ') {
                val nextSyllable = if (i + 1 < normalized.length) {
                    val pair = if (i + 2 < normalized.length) normalized.substring(i + 1, i + 3) else ""
                    KANA_DIGRAPHS[pair] ?: KANA_MONOGRAPHS[normalized[i + 1]]
                } else null
                val firstConsonant = nextSyllable?.firstOrNull()?.takeIf { it in 'a'..'z' && it !in "aiueon" }
                if (firstConsonant != null) {
                    out.append(if (firstConsonant == 'c') 't' else firstConsonant)
                }
                i++
                continue
            }

            if (cur == 'ー') {
                val lastVowel = out.lastOrNull()?.takeIf { it in "aiueo" }
                if (lastVowel != null) out.append(lastVowel)
                i++
                continue
            }

            if (cur == 'ん') {
                val next = normalized.getOrNull(i + 1)
                val nextRomaji = next?.let { KANA_MONOGRAPHS[it] }
                val firstNext = nextRomaji?.firstOrNull()
                when {
                    firstNext == null -> out.append("n")
                    firstNext in "bmp" -> out.append("m")
                    firstNext in "aiueoy" -> out.append("n'")
                    else -> out.append("n")
                }
                i++
                continue
            }

            if (i + 1 < normalized.length) {
                val pair = normalized.substring(i, i + 2)
                val digraph = KANA_DIGRAPHS[pair]
                if (digraph != null) {
                    out.append(digraph)
                    i += 2
                    continue
                }
            }

            val mono = KANA_MONOGRAPHS[cur]
            if (mono != null) {
                out.append(mono)
            } else {
                out.append(cur)
            }
            i++
        }
        return out.toString()
    }

    private data class KanjiMatch(
        val key: String,
        val reading: String,
        val isOpenStem: Boolean
    )

    private fun matchJapaneseCompoundOrStem(source: String, startIndex: Int): KanjiMatch? {
        val maxLen = minOf(6, source.length - startIndex)
        for (len in maxLen downTo 1) {
            val rawSub = source.substring(startIndex, startIndex + len)
            val sub = buildString(rawSub.length) {
                for (c in rawSub) append(JapaneseKanjiTable.normalizeKanji(c))
            }
            JapaneseKanjiTable.STEMS[sub]?.let { reading ->
                return KanjiMatch(rawSub, reading, isOpenStem = true)
            }
            JapaneseKanjiTable.COMPOUNDS[sub]?.let { reading ->
                return KanjiMatch(rawSub, reading, isOpenStem = false)
            }
        }
        return null
    }

    private fun romanizeHangulRun(text: String): String {
        val out = StringBuilder(text.length * 3)
        for (ch in text) {
            val code = ch.code
            if (code in 0xAC00..0xD7A3) {
                val sIndex = code - 0xAC00
                val initial = sIndex / (21 * 28)
                val medial = (sIndex % (21 * 28)) / 28
                val finalIdx = sIndex % 28
                out.append(HANGUL_INITIALS[initial])
                out.append(HANGUL_MEDIALS[medial])
                out.append(HANGUL_FINALS[finalIdx])
            } else {
                out.append(ch)
            }
        }
        return out.toString()
    }

    private fun romanizeCyrillicRun(text: String): String {
        val out = StringBuilder(text.length * 2)
        for (ch in text) {
            val lower = ch.lowercaseChar()
            val mapped = CYRILLIC_MAP[lower]
            if (mapped != null) {
                if (ch.isUpperCase() && mapped.isNotEmpty()) {
                    out.append(mapped.replaceFirstChar { it.uppercase() })
                } else {
                    out.append(mapped)
                }
            } else {
                out.append(ch)
            }
        }
        return out.toString()
    }

    private fun icuTransliterate(input: String): String? = runCatching {
        val clazz = Class.forName("android.icu.text.Transliterator")
        val getInstance = clazz.getMethod("getInstance", String::class.java)
        val transliterate = clazz.getMethod("transliterate", String::class.java)
        val instance = getInstance.invoke(null, "Any-Latin; Latin-ASCII")
        val raw = transliterate.invoke(instance, input) as? String ?: return null
        val nfd = Normalizer.normalize(raw, Normalizer.Form.NFD)
        nfd.replace(Regex("\\p{M}+"), "").trim()
    }.getOrNull()

    private fun isDistinctiveJapaneseKana(ch: Char): Boolean =
        ch in '\u3041'..'\u3096' || ch in '\u30A1'..'\u30F6'

    private fun isJapaneseKana(ch: Char): Boolean =
        ch in '\u3040'..'\u309F' || ch in '\u30A0'..'\u30FA'

    internal fun isCjkIdeograph(ch: Char): Boolean =
        ch in '\u4E00'..'\u9FFF' || ch in '\u3400'..'\u4DBF' || ch in '\uF900'..'\uFAFF'

    private fun isHangul(ch: Char): Boolean =
        ch in '\uAC00'..'\uD7AF' || ch in '\u1100'..'\u11FF' || ch in '\u3130'..'\u318F'

    private fun isCyrillic(ch: Char): Boolean =
        ch in '\u0400'..'\u04FF'

    private val CHINESE_STRONG_MARKERS = setOf(
        '这', '那', '们', '着', '没', '还', '说', '对', '会', '里', '为', '只', '从', '给', '让',
        '把', '被', '吗', '呢', '吧', '呀', '哦', '的', '了', '我', '你', '他', '她', '是', '在',
        '个', '么', '过', '谁', '怎', '因', '所', '虽', '但', '已', '经', '刚', '将', '就',
        '都', '很', '太', '真', '别', '并', '又', '再', '却', '而', '且', '凭', '懂', '爱',
        '梦', '听', '见', '开', '关', '门', '风', '云', '泪', '飞', '话', '语'
    )

    private val JAPANESE_SHINJITAI_MARKERS = setOf(
        '駅', '桜', '恋', '涙', '夢', '帰', '転', '届', '咲', '込', '働', '冴', '繋', '嘘', '瞳',
        '翼', '掴', '辿', '揺', '輝', '駆', '覗', '滲', '眩', '儚', '凛', '翔', '蒼', '碧',
        '響', '願', '祈', '抱', '守', '消', '忘', '覚', '泣', '歩', '待', '僕', '俺', '誰', '何',
        '今', '闇', '風'
    )

    private val HANGUL_INITIALS = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h"
    )
    private val HANGUL_MEDIALS = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i"
    )
    private val HANGUL_FINALS = arrayOf(
        "", "k", "k", "ks", "n", "nj", "nh", "t", "l", "lk", "lm", "lb", "ls", "lt", "lp", "lh", "m", "p", "ps", "t", "t", "ng", "t", "t", "k", "t", "p", "t"
    )

    private val CYRILLIC_MAP = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d",
        'е' to "e", 'ё' to "yo", 'ж' to "zh", 'з' to "z", 'и' to "i",
        'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n",
        'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t",
        'у' to "u", 'ф' to "f", 'х' to "kh", 'ц' to "ts", 'ч' to "ch",
        'ш' to "sh", 'щ' to "shch", 'ъ' to "", 'ы' to "y", 'ь' to "",
        'э' to "e", 'ю' to "yu", 'я' to "ya", 'і' to "i", 'ї' to "yi",
        'є' to "ye", 'ґ' to "g"
    )

    private val KANA_DIGRAPHS = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho", "しぇ" to "she",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo", "じぇ" to "je",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho", "ちぇ" to "che",
        "ぢゃ" to "ja", "ぢゅ" to "ju", "ぢょ" to "jo",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "てぃ" to "ti", "でぃ" to "di", "てゅ" to "tyu", "でゅ" to "dyu",
        "とぅ" to "tu", "どぅ" to "du",
        "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo", "ふゅ" to "fyu",
        "うぃ" to "wi", "うぇ" to "we", "うぉ" to "wo",
        "ゔぁ" to "va", "ゔぃ" to "vi", "ゔぇ" to "ve", "ゔぉ" to "vo",
        "つぁ" to "tsa", "つぃ" to "tsi", "つぇ" to "tse", "つぉ" to "tso",
        "くぁ" to "kwa", "ぐぁ" to "gwa", "すぃ" to "si", "ずぃ" to "zi"
    )

    private val KANA_MONOGRAPHS = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'ゐ' to "wi", 'ゑ' to "we", 'を' to "o",
        'ん' to "n", 'ゔ' to "vu"
    )
}
