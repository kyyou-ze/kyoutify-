package com.example.model

enum class LyricsSource {
    LOCAL_SIDECAR,
    EMBEDDED_TAG,
    REMOTE_LRCLIB,
    USER_SAVED,
    NONE
}

data class LyricWordSegment(
    val startTimeMs: Long,
    val endTimeMs: Long?,
    val text: String
)

data class LyricsMetadata(
    val id: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val length: String? = null,
    val offsetMs: Long = 0L
)

data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val secondaryText: String? = null,
    val segments: List<LyricWordSegment> = emptyList(),
    val isInstrumental: Boolean = false
) {
    fun activeSegmentIndex(positionMs: Long): Int {
        if (segments.isEmpty()) return -1
        var active = -1
        for (i in segments.indices) {
            if (segments[i].startTimeMs <= positionMs + 60L) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}

data class LyricsData(
    val lines: List<LyricLine> = emptyList(),
    val isSynced: Boolean = false,
    val hasEnhancedWords: Boolean = false,
    val hasDualLanguage: Boolean = false,
    val metadata: LyricsMetadata = LyricsMetadata(),
    val rawText: String = "",
    val source: LyricsSource = LyricsSource.NONE,
    val userOffsetMs: Long = 0L
) {
    fun activeLineIndex(positionMs: Long): Int {
        if (!isSynced || lines.isEmpty()) return -1
        val adjusted = (positionMs - userOffsetMs).coerceAtLeast(0L)
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= adjusted + 120L) {
                active = i
            } else {
                break
            }
        }
        return active
    }

    fun adjustedPositionMs(positionMs: Long): Long =
        (positionMs - userOffsetMs).coerceAtLeast(0L)
}

object LrcParser {
    private val LINE_TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val WORD_TIMESTAMP_REGEX = Regex("""<(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?>""")
    private val METADATA_TAG_REGEX = Regex("""^\[([a-zA-Z]+):(.*)]$""")

    fun parse(
        raw: String,
        source: LyricsSource = LyricsSource.USER_SAVED,
        userOffsetMs: Long = 0L
    ): LyricsData {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return LyricsData(source = LyricsSource.NONE, userOffsetMs = userOffsetMs)
        }

        val songScriptHint = LyricsRomanizer.detectSongScript(trimmed)

        var idTag: String? = null
        var titleTag: String? = null
        var artistTag: String? = null
        var albumTag: String? = null
        var lengthTag: String? = null
        var offsetMs = 0L

        val rawSyncedEntries = mutableListOf<Pair<Long, String>>()
        val plainLines = mutableListOf<LyricLine>()

        trimmed.lineSequence().forEach { line ->
            val cleanLine = line.trim()
            if (cleanLine.isEmpty()) return@forEach

            val lineMatches = LINE_TIMESTAMP_REGEX.findAll(cleanLine).toList()
            if (lineMatches.isNotEmpty()) {
                val contentPart = LINE_TIMESTAMP_REGEX.replace(cleanLine, "")
                lineMatches.forEach { match ->
                    val ts = parseMatchToMs(match)
                    rawSyncedEntries.add(ts to contentPart)
                }
            } else {
                val metaMatch = METADATA_TAG_REGEX.matchEntire(cleanLine)
                if (metaMatch != null) {
                    val key = metaMatch.groupValues[1].lowercase()
                    val value = metaMatch.groupValues[2].trim()
                    when (key) {
                        "id" -> idTag = value.ifEmpty { null }
                        "ti" -> titleTag = value.ifEmpty { null }
                        "ar" -> artistTag = value.ifEmpty { null }
                        "al" -> albumTag = value.ifEmpty { null }
                        "length" -> lengthTag = value.ifEmpty { null }
                        "offset" -> offsetMs = value.toLongOrNull() ?: 0L
                    }
                } else {
                    val parts = cleanLine.split("||", limit = 2)
                    val primaryText = parts[0].trim()
                    val explicitSecondary = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
                    val autoSecondary = explicitSecondary
                        ?: LyricsRomanizer.romanize(primaryText, songScriptHint)
                    plainLines.add(
                        LyricLine(
                            timestampMs = 0L,
                            text = primaryText,
                            secondaryText = autoSecondary
                        )
                    )
                }
            }
        }

        val metadata = LyricsMetadata(
            id = idTag,
            title = titleTag,
            artist = artistTag,
            album = albumTag,
            length = lengthTag,
            offsetMs = offsetMs
        )

        if (rawSyncedEntries.isNotEmpty()) {
            // Pair same-timestamp lines as primary + dual-line translation
            val adjusted = rawSyncedEntries
                .map { (ts, content) -> ((ts - offsetMs).coerceAtLeast(0L)) to content }
                .sortedBy { it.first }

            data class GroupedEntry(
                val timestampMs: Long,
                val primary: String,
                val secondary: String?
            )

            val grouped = mutableListOf<GroupedEntry>()
            for ((ts, content) in adjusted) {
                val inlineParts = content.split("||", limit = 2)
                val primaryPart = inlineParts[0]
                val inlineSecondary = inlineParts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }

                val last = grouped.lastOrNull()
                if (last != null && last.timestampMs == ts && last.secondary == null &&
                    last.primary.isNotBlank() && primaryPart.isNotBlank()
                ) {
                    grouped[grouped.lastIndex] = last.copy(secondary = primaryPart.trim())
                } else {
                    grouped.add(GroupedEntry(ts, primaryPart, inlineSecondary))
                }
            }

            var anyEnhancedWords = false
            var anyDualLang = false

            val builtLines = grouped.mapIndexed { index, entry ->
                val lineTs = entry.timestampMs
                val contentPart = entry.primary
                val secondaryText = entry.secondary?.let { sec ->
                    WORD_TIMESTAMP_REGEX.replace(sec, "").trim().takeIf { it.isNotEmpty() }
                }
                if (secondaryText != null) anyDualLang = true

                val nextLineTs = grouped.getOrNull(index + 1)?.timestampMs
                val wordMatches = WORD_TIMESTAMP_REGEX.findAll(contentPart).toList()

                if (wordMatches.isEmpty()) {
                    val cleanText = contentPart.trim()
                    if (cleanText.isEmpty()) {
                        LyricLine(
                            timestampMs = lineTs,
                            text = "",
                            secondaryText = null,
                            segments = emptyList(),
                            isInstrumental = true
                        )
                    } else {
                        val finalSecondary = secondaryText
                            ?: LyricsRomanizer.romanize(cleanText, songScriptHint)
                        if (finalSecondary != null) anyDualLang = true
                        LyricLine(
                            timestampMs = lineTs,
                            text = cleanText,
                            secondaryText = finalSecondary,
                            segments = emptyList(),
                            isInstrumental = false
                        )
                    }
                } else {
                    anyEnhancedWords = true
                    val segments = parseEnhancedWordSegments(
                        lineStartMs = lineTs,
                        nextLineStartMs = nextLineTs,
                        offsetMs = offsetMs,
                        contentPart = contentPart,
                        wordMatches = wordMatches
                    )
                    val joinedText = segments.joinToString("") { it.text }.trim()
                    if (joinedText.isEmpty()) {
                        LyricLine(
                            timestampMs = lineTs,
                            text = "",
                            secondaryText = null,
                            segments = emptyList(),
                            isInstrumental = true
                        )
                    } else {
                        val finalSecondary = secondaryText
                            ?: LyricsRomanizer.romanize(joinedText, songScriptHint)
                        if (finalSecondary != null) anyDualLang = true
                        LyricLine(
                            timestampMs = lineTs,
                            text = joinedText,
                            secondaryText = finalSecondary,
                            segments = segments,
                            isInstrumental = false
                        )
                    }
                }
            }

            return LyricsData(
                lines = builtLines,
                isSynced = true,
                hasEnhancedWords = anyEnhancedWords,
                hasDualLanguage = anyDualLang,
                metadata = metadata,
                rawText = trimmed,
                source = source,
                userOffsetMs = userOffsetMs
            )
        }

        return LyricsData(
            lines = plainLines,
            isSynced = false,
            hasEnhancedWords = false,
            hasDualLanguage = plainLines.any { it.secondaryText != null },
            metadata = metadata,
            rawText = trimmed,
            source = source,
            userOffsetMs = userOffsetMs
        )
    }

    private fun parseEnhancedWordSegments(
        lineStartMs: Long,
        nextLineStartMs: Long?,
        offsetMs: Long,
        contentPart: String,
        wordMatches: List<MatchResult>
    ): List<LyricWordSegment> {
        val segments = mutableListOf<LyricWordSegment>()
        val firstMatch = wordMatches.first()

        val prefixText = contentPart.substring(0, firstMatch.range.first)
        if (prefixText.isNotEmpty()) {
            val firstTagMs = (parseMatchToMs(firstMatch) - offsetMs).coerceAtLeast(lineStartMs)
            segments.add(
                LyricWordSegment(
                    startTimeMs = lineStartMs,
                    endTimeMs = firstTagMs,
                    text = prefixText
                )
            )
        }

        for (i in wordMatches.indices) {
            val currentMatch = wordMatches[i]
            val segStart = (parseMatchToMs(currentMatch) - offsetMs).coerceAtLeast(0L)
            val nextMatch = wordMatches.getOrNull(i + 1)
            val textEndIdx = nextMatch?.range?.first ?: contentPart.length
            val segText = contentPart.substring(currentMatch.range.last + 1, textEndIdx)

            if (segText.isNotEmpty()) {
                val segEnd = if (nextMatch != null) {
                    (parseMatchToMs(nextMatch) - offsetMs).coerceAtLeast(segStart)
                } else {
                    nextLineStartMs?.takeIf { it > segStart } ?: (segStart + 1_500L)
                }
                segments.add(
                    LyricWordSegment(
                        startTimeMs = segStart,
                        endTimeMs = segEnd,
                        text = segText
                    )
                )
            }
        }

        return segments
    }

    private fun parseMatchToMs(match: MatchResult): Long {
        val minutes = match.groupValues[1].toLongOrNull() ?: 0L
        val seconds = match.groupValues[2].toLongOrNull() ?: 0L
        val fractionRaw = match.groupValues[3]
        val millis = when (fractionRaw.length) {
            0 -> 0L
            1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
            else -> fractionRaw.take(3).toLongOrNull() ?: 0L
        }
        return minutes * 60_000L + seconds * 1_000L + millis
    }

    fun stripAllTimestamps(raw: String): String {
        return raw.lines()
            .map { line ->
                val noLineTs = LINE_TIMESTAMP_REGEX.replace(line, "")
                val noWordTs = WORD_TIMESTAMP_REGEX.replace(noLineTs, "")
                val trimmed = noWordTs.trim()
                if (METADATA_TAG_REGEX.matches(line.trim())) "" else trimmed
            }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    fun formatTimestamp(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val minutes = safeMs / 60_000L
        val seconds = (safeMs % 60_000L) / 1000L
        val centis = (safeMs % 1000L) / 10L
        return "[%02d:%02d.%02d]".format(minutes, seconds, centis)
    }
}
