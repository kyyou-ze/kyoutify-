package com.example.model

enum class LyricsSource {
    LOCAL_SIDECAR,
    EMBEDDED_TAG,
    USER_SAVED,
    NONE
}

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class LyricsData(
    val lines: List<LyricLine> = emptyList(),
    val isSynced: Boolean = false,
    val rawText: String = "",
    val source: LyricsSource = LyricsSource.NONE
) {
    fun activeLineIndex(positionMs: Long): Int {
        if (!isSynced || lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs + 150L) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}

object LrcParser {
    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val METADATA_TAG_REGEX = Regex("""^\[[a-zA-Z]+:.*]$""")

    fun parse(raw: String, source: LyricsSource = LyricsSource.USER_SAVED): LyricsData {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return LyricsData(source = LyricsSource.NONE)
        }

        val syncedLines = mutableListOf<LyricLine>()
        val plainLines = mutableListOf<LyricLine>()

        trimmed.lineSequence().forEach { line ->
            val cleanLine = line.trim()
            if (cleanLine.isEmpty()) return@forEach

            val matches = TIMESTAMP_REGEX.findAll(cleanLine).toList()
            if (matches.isNotEmpty()) {
                val lyricText = TIMESTAMP_REGEX.replace(cleanLine, "").trim()
                if (lyricText.isNotEmpty()) {
                    matches.forEach { match ->
                        val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                        val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                        val fractionRaw = match.groupValues[3]
                        val millis = when (fractionRaw.length) {
                            0 -> 0L
                            1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                            2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                            else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                        }
                        val totalMs = minutes * 60_000L + seconds * 1_000L + millis
                        syncedLines.add(LyricLine(timestampMs = totalMs, text = lyricText))
                    }
                }
            } else if (!METADATA_TAG_REGEX.matches(cleanLine)) {
                plainLines.add(LyricLine(timestampMs = 0L, text = cleanLine))
            }
        }

        return if (syncedLines.isNotEmpty()) {
            LyricsData(
                lines = syncedLines.sortedBy { it.timestampMs },
                isSynced = true,
                rawText = trimmed,
                source = source
            )
        } else {
            LyricsData(
                lines = plainLines,
                isSynced = false,
                rawText = trimmed,
                source = source
            )
        }
    }

    fun formatTimestamp(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val minutes = safeMs / 60_000L
        val seconds = (safeMs % 60_000L) / 1000L
        val centis = (safeMs % 1000L) / 10L
        return "[%02d:%02d.%02d]".format(minutes, seconds, centis)
    }
}
