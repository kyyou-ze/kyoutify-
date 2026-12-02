package com.example.data.repository

import com.example.model.Track
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class SonicBlendProfile(
    val alias: String,
    val archetypeTitle: String,
    val badgeCode: String,
    val axisScores: List<Float>,
    val topArtist: String? = null,
    val topMoods: List<String> = emptyList(),
    val signatureTitle: String? = null,
    val signatureArtist: String? = null,
    val accentTheme: String = "SAGE"
)

data class BlendAxisComparison(
    val label: String,
    val myScore: Float,
    val friendScore: Float
)

data class SonicBlendResult(
    val friend: SonicBlendProfile,
    val compatibilityPercent: Int,
    val duetTitle: String,
    val duetSummary: String,
    val axisComparisons: List<BlendAxisComparison>,
    val sharedMoods: List<String>,
    val sharedArtists: List<String>,
    val blendedTracks: List<Track>
)

object SonicBlendEngine {

    val AXIS_LABELS = listOf("Eksplorasi", "Lirik", "Fokus", "Hi-Res", "Kurasi")
    private const val CODE_PREFIX = "KYB1:"

    fun buildMyProfile(
        alias: String,
        archetypeTitle: String,
        badgeCode: String,
        axes: List<Pair<String, Float>>,
        topArtist: String?,
        allTracks: List<Track>,
        signatureTrack: Track?,
        accentTheme: String
    ): SonicBlendProfile {
        val topMoods = allTracks
            .flatMap { it.moodTags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .map { it.key }

        val normalizedScores = AXIS_LABELS.mapIndexed { idx, label ->
            val found = axes.firstOrNull { it.first.equals(label, ignoreCase = true) }?.second
                ?: axes.getOrNull(idx)?.second
                ?: 0.5f
            found.coerceIn(0.1f, 1f)
        }

        return SonicBlendProfile(
            alias = alias.trim().ifBlank { "Pendengar Kyoutify" }.take(36),
            archetypeTitle = archetypeTitle.trim().ifBlank { "Arsitek Fokus" }.take(50),
            badgeCode = badgeCode.trim().ifBlank { "KYO-FC" }.take(12),
            axisScores = normalizedScores,
            topArtist = topArtist?.trim()?.takeIf { it.isNotBlank() }?.take(60),
            topMoods = topMoods,
            signatureTitle = signatureTrack?.title?.trim()?.takeIf { it.isNotBlank() }?.take(80),
            signatureArtist = signatureTrack?.artist?.trim()?.takeIf { it.isNotBlank() }?.take(60),
            accentTheme = accentTheme
        )
    }

    fun shortBlendIdForUid(uid: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("kyoutify_blend_v1:$uid".toByteArray(Charsets.UTF_8))
        val hex = digest.take(4).joinToString("") { "%02X".format(it) }
        return "KYB$hex"
    }

    @Serializable
    private data class BlendCodeWirePayload(
        val a: String = "",
        val t: String = "",
        val b: String = "",
        val s: List<Int> = emptyList(),
        val r: String? = null,
        val m: List<String> = emptyList(),
        val gt: String? = null,
        val ga: String? = null,
        val c: String = "SAGE"
    )

    private val blendJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    fun encodeBlendCode(profile: SonicBlendProfile): String {
        val wire = BlendCodeWirePayload(
            a = profile.alias.take(36),
            t = profile.archetypeTitle.take(50),
            b = profile.badgeCode.take(12),
            s = profile.axisScores.take(5).map { score ->
                (score.coerceIn(0.05f, 1f) * 100f).roundToInt()
            },
            r = profile.topArtist?.trim()?.takeIf { it.isNotBlank() }?.take(60),
            m = profile.topMoods.take(4),
            gt = profile.signatureTitle?.trim()?.takeIf { it.isNotBlank() }?.take(80),
            ga = profile.signatureArtist?.trim()?.takeIf { it.isNotBlank() }?.take(60),
            c = profile.accentTheme.take(16)
        )
        val bytes = blendJson.encodeToString(wire).toByteArray(Charsets.UTF_8)
        return CODE_PREFIX + encodeBase64Url(bytes)
    }

    fun decodeBlendCode(raw: String): SonicBlendProfile? {
        val cleaned = raw.trim().replace("\n", "").replace("\r", "").replace(" ", "")
        if (!cleaned.startsWith(CODE_PREFIX, ignoreCase = true)) return null
        val payloadPart = cleaned.substring(CODE_PREFIX.length)
        if (payloadPart.isBlank()) return null

        return runCatching {
            val bytes = decodeBase64Url(payloadPart) ?: return null
            val wire = blendJson.decodeFromString<BlendCodeWirePayload>(String(bytes, Charsets.UTF_8))
            if (wire.s.size < 3) return null
            val scores = (0 until 5).map { idx ->
                val rawPct = wire.s.getOrElse(idx) { 50 }
                (rawPct / 100f).coerceIn(0.05f, 1f)
            }
            SonicBlendProfile(
                alias = wire.a.trim().ifBlank { "Teman Sonic" },
                archetypeTitle = wire.t.trim().ifBlank { "Penjelajah Nada" },
                badgeCode = wire.b.trim().ifBlank { "KYO-EX" },
                axisScores = scores,
                topArtist = wire.r?.trim()?.takeIf { it.isNotBlank() },
                topMoods = wire.m.map { it.trim() }.filter { it.isNotBlank() },
                signatureTitle = wire.gt?.trim()?.takeIf { it.isNotBlank() },
                signatureArtist = wire.ga?.trim()?.takeIf { it.isNotBlank() },
                accentTheme = wire.c.trim().ifBlank { "SAGE" }
            )
        }.getOrNull()
    }

    fun looksLikeCloudBlendCode(raw: String): Boolean {
        val trimmed = raw.trim().uppercase()
        return trimmed.matches(Regex("^KYB[A-Z0-9_\\-]{4,32}$")) && !trimmed.startsWith("KYB1:")
    }

    fun computeBlendMatch(
        mine: SonicBlendProfile,
        friend: SonicBlendProfile,
        localTracks: List<Track>
    ): SonicBlendResult {
        val comparisons = AXIS_LABELS.mapIndexed { idx, label ->
            val m = mine.axisScores.getOrElse(idx) { 0.5f }.coerceIn(0.05f, 1f)
            val f = friend.axisScores.getOrElse(idx) { 0.5f }.coerceIn(0.05f, 1f)
            BlendAxisComparison(label = label, myScore = m, friendScore = f)
        }

        val avgDiff = comparisons.map { abs(it.myScore - it.friendScore) }.average().toFloat()
        val axisSimilarity = (1f - avgDiff * 1.15f).coerceIn(0.32f, 0.96f)

        val myMoodSet = mine.topMoods.map { it.lowercase() }.toSet()
        val friendMoods = friend.topMoods.filter { it.lowercase() in myMoodSet }
        val moodBonus = (friendMoods.size * 0.045f).coerceAtMost(0.12f)

        val myArtists = listOfNotNull(mine.topArtist, mine.signatureArtist).map { it.lowercase() }.toSet()
        val friendArtists = listOfNotNull(friend.topArtist, friend.signatureArtist)
        val sharedArtists = friendArtists.filter { it.lowercase() in myArtists }.distinct()
        val artistBonus = if (sharedArtists.isNotEmpty()) 0.08f else 0f

        val rawScore = (axisSimilarity * 0.86f + moodBonus + artistBonus) * 100f
        val compatibilityPercent = rawScore.roundToInt().coerceIn(48, 99)

        val strongestSharedAxis = comparisons.maxByOrNull { (it.myScore + it.friendScore) * 0.5f - abs(it.myScore - it.friendScore) }?.label ?: "Fokus"

        val (duetTitle, duetSummary) = when {
            compatibilityPercent >= 88 -> "Frekuensi Kembar • $strongestSharedAxis" to
                "Selera kalian beresonansi sangat dekat pada dimensi $strongestSharedAxis dan ritme mendengarkan."
            compatibilityPercent >= 74 -> "Resonansi Harmoni • $strongestSharedAxis" to
                "Keseimbangan apik antara ${mine.archetypeTitle} dan ${friend.archetypeTitle}, berpusat di $strongestSharedAxis."
            compatibilityPercent >= 60 -> "Dialog Dua Nada" to
                "Perpaduan kontras yang saling melengkapi—cocok untuk bertukar rekomendasi lagu baru."
            else -> "Eksplorasi Lintas Spektrum" to
                "Dua sudut dunia musik yang berbeda—membuka pintu penemuan lagu paling segar."
        }

        val blendedTracks = rankBlendedTracks(mine, friend, friendMoods, localTracks)

        return SonicBlendResult(
            friend = friend,
            compatibilityPercent = compatibilityPercent,
            duetTitle = duetTitle,
            duetSummary = duetSummary,
            axisComparisons = comparisons,
            sharedMoods = friendMoods,
            sharedArtists = sharedArtists,
            blendedTracks = blendedTracks
        )
    }

    private fun rankBlendedTracks(
        mine: SonicBlendProfile,
        friend: SonicBlendProfile,
        sharedMoods: List<String>,
        localTracks: List<Track>
    ): List<Track> {
        if (localTracks.isEmpty()) return emptyList()
        val targetArtists = listOfNotNull(
            mine.topArtist,
            mine.signatureArtist,
            friend.topArtist,
            friend.signatureArtist
        ).map { it.lowercase() }.toSet()
        val targetMoods = (sharedMoods + friend.topMoods + mine.topMoods).map { it.lowercase() }.toSet()
        val highHiResPref = ((mine.axisScores.getOrElse(3) { 0f } + friend.axisScores.getOrElse(3) { 0f }) * 0.5f) >= 0.45f

        return localTracks
            .sortedByDescending { track ->
                var score = 0
                val artistLow = track.artist.lowercase()
                if (targetArtists.any { artistLow.contains(it) || it.contains(artistLow) }) score += 50
                if (track.moodTags.any { it.lowercase() in targetMoods }) score += 26
                if (highHiResPref && track.isHiRes) score += 14
                if (track.playCount > 0) score += (track.playCount.coerceAtMost(8) * 2)
                if (track.title.equals(mine.signatureTitle, ignoreCase = true) ||
                    track.title.equals(friend.signatureTitle, ignoreCase = true)
                ) {
                    score += 35
                }
                score
            }
            .take(12)
    }

    // Pure-Kotlin RFC 4648 Base64URL (works on minSdk 24 AND pure JVM unit tests)
    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private fun encodeBase64Url(input: ByteArray): String {
        val sb = StringBuilder((input.size * 4 + 2) / 3)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val b1 = if (hasB1) (input[i + 1].toInt() and 0xFF) else 0
            val hasB2 = i + 2 < input.size
            val b2 = if (hasB2) (input[i + 2].toInt() and 0xFF) else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(B64_ALPHABET[(triple ushr 18) and 0x3F])
            sb.append(B64_ALPHABET[(triple ushr 12) and 0x3F])
            if (hasB1) sb.append(B64_ALPHABET[(triple ushr 6) and 0x3F])
            if (hasB2) sb.append(B64_ALPHABET[triple and 0x3F])
            i += 3
        }
        return sb.toString()
    }

    private fun decodeBase64Url(encoded: String): ByteArray? {
        val clean = encoded.trimEnd('=')
        if (clean.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var buffer = 0
        var bitsCollected = 0
        for (ch in clean) {
            val idx = when (ch) {
                '+' -> 62
                '/' -> 63
                else -> B64_ALPHABET.indexOf(ch)
            }
            if (idx < 0) return null
            buffer = (buffer shl 6) or idx
            bitsCollected += 6
            if (bitsCollected >= 8) {
                bitsCollected -= 8
                out.add(((buffer ushr bitsCollected) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
