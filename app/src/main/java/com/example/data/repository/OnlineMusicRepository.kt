package com.example.data.repository

import com.example.model.OnlineTrack
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import org.json.JSONArray
import org.json.JSONObject

data class OnlineBrowseResult(
    val items: List<OnlineTrack>,
    val total: Int,
    val page: Int
)

enum class OnlineSort(val value: String) {
    RELEVANT(""),
    POPULAR("downloads desc"),
    TERBARU("publicdate desc")
}

/**
 * Katalog lagu penuh bebas API key dari kombinasi:
 * 1. Katalog Musik Terkini (YouTube Music WEB_REMIX + Piped + Invidious) — lagu pop/Indonesia/global terbaru penuh.
 * 2. Audius Open Catalog (api.audius.co/v1) — lagu penuh langsung diputar + sampul resolusi tinggi.
 * 3. Internet Archive (archive.org) — trek musik penuh CC/publik & rekaman konser/akustik.
 * Tidak menggunakan pratinjau 30 detik.
 */
object OnlineMusicRepository {

    const val PAGE_SIZE = 24
    private const val AUDIUS_APP_NAME = "Kyoutify"

    private val PIPED_INSTANCES = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee",
        "https://pipedapi.ngn.tf",
        "https://pipedapi.ducks.party",
        "https://pipedapi.darkness.services",
        "https://pipedapi.reallyaweso.me",
        "https://pipedapi.leptons.xyz",
        "https://pipedapi.r4fo.com"
    )

    private val INVIDIOUS_INSTANCES = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://yewtu.be",
        "https://invidious.privacyredirect.com",
        "https://iv.datura.network",
        "https://inv.us.projectsegfau.lt",
        "https://invidious.f5.si"
    )

    /** Stream yt yang sudah berhasil di-resolve, dibatasi LRU agar memori tidak tumbuh tanpa batas. */
    private const val MAX_RESOLVED_STREAM_CACHE = 128
    private val resolvedStreamCache = object : LinkedHashMap<String, OnlineTrack>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, OnlineTrack>?): Boolean {
            return size > MAX_RESOLVED_STREAM_CACHE
        }
    }

    /** Skor keandalan mirror publik; mirror yang sering gagal otomatis turun prioritasnya. */
    private val instanceHealth = java.util.concurrent.ConcurrentHashMap<String, Int>()

    private fun healthyInstances(candidates: List<String>): List<String> =
        candidates.sortedByDescending { instanceHealth[it] ?: 100 }

    private fun reportInstance(base: String, ok: Boolean) {
        val current = instanceHealth[base] ?: 100
        val next = (if (ok) current + 20 else current - 25).coerceIn(0, 100)
        instanceHealth[base] = next
    }

    @Synchronized
    private fun cacheResolvedStream(track: OnlineTrack) {
        if (track.identifier.startsWith("yt:") && !track.streamUrl.isNullOrBlank()) {
            resolvedStreamCache[track.identifier] = track
        }
    }

    @Synchronized
    private fun cachedResolvedStream(track: OnlineTrack): OnlineTrack? {
        val cached = resolvedStreamCache[track.identifier]?.takeIf { it.isPlayable } ?: return null
        return cached.copy(
            title = track.title,
            artist = track.artist.ifBlank { cached.artist },
            artworkUrl = track.artworkUrl ?: cached.artworkUrl,
            durationMs = track.durationMs.takeIf { ms -> ms > 0L } ?: cached.durationMs
        )
    }

    @Volatile
    private var cachedVisitorData: String? = null

    private val indonesianGenreAliases = mapOf(
        "klasik" to "classical",
        "orkestra" to "orchestra",
        "akustik" to "acoustic",
        "musik tidur" to "sleep ambient",
        "relaksasi" to "ambient",
        "fokus" to "instrumental",
        "semangat" to "upbeat",
        "lagu jepang" to "jpop anime",
        "jepang" to "japanese"
    )

    internal data class SearchIntent(
        val cleanQuery: String,
        val preferPublisherOrCreator: Boolean
    )

    internal fun parseSearchIntent(rawTerm: String): SearchIntent {
        val trimmed = rawTerm.trim()
        val prefixRegex = Regex(
            """^(?:penerbit|publisher|label|pembuat|pencipta|komposer|composer|writer|produser|producer|creator|channel|kanal)\s*[:=]\s*""",
            RegexOption.IGNORE_CASE
        )
        val phraseRegex = Regex(
            """^(?:lagu\s+(?:dari|ciptaan|buatan|karya|penerbit|label)|ciptaan|buatan|karya|penerbit|rilisan)\s+""",
            RegexOption.IGNORE_CASE
        )
        val hasPrefix = prefixRegex.containsMatchIn(trimmed)
        val hasPhrase = !hasPrefix && phraseRegex.containsMatchIn(trimmed)
        val stripped = when {
            hasPrefix -> prefixRegex.replace(trimmed, "").trim()
            hasPhrase -> phraseRegex.replace(trimmed, "").trim()
            else -> trimmed
        }.ifBlank { trimmed }

        val mappedTerm = indonesianGenreAliases[stripped.lowercase()] ?: stripped
        val sanitized = mappedTerm
            .replace(Regex("""["\\()\[\]{}:*~?!]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return SearchIntent(
            cleanQuery = sanitized,
            preferPublisherOrCreator = hasPrefix || hasPhrase
        )
    }

    suspend fun browse(
        searchTerm: String,
        page: Int,
        sort: OnlineSort = OnlineSort.POPULAR
    ): OnlineBrowseResult = withContext(Dispatchers.IO) {
        val safePage = page.coerceAtLeast(1)
        val intent = parseSearchIntent(searchTerm)
        val sanitized = intent.cleanQuery

        if (sanitized.isEmpty()) {
            if (safePage == 1) {
                return@withContext coroutineScope {
                    val trendingQuery = when (sort) {
                        OnlineSort.TERBARU -> "lagu indonesia terbaru hits rilis baru"
                        else -> "lagu indonesia viral terbaru hits populer"
                    }
                    val modernDeferred = async {
                        searchModernMusicCatalog(trendingQuery, preferPublisherOrCreator = false)
                    }
                    val audiusDeferred = async {
                        if (sort == OnlineSort.TERBARU) emptyList() else fetchAudiusTrending()
                    }
                    val archiveDeferred = async {
                        browseArchive(sanitized = "", page = 1, sort = sort)
                    }

                    val modernItems = modernDeferred.await()
                    val audiusItems = audiusDeferred.await()
                    val archiveResult = archiveDeferred.await()

                    val combined = (modernItems + audiusItems + archiveResult.items)
                        .distinctBy { it.identifier }
                    OnlineBrowseResult(
                        items = combined,
                        total = maxOf(combined.size, archiveResult.total + modernItems.size + audiusItems.size),
                        page = safePage
                    )
                }
            }
            return@withContext browseArchive(sanitized = "", page = safePage, sort = sort)
        }

        if (safePage == 1) {
            coroutineScope {
                val modernDeferred = async {
                    searchModernMusicCatalog(sanitized, preferPublisherOrCreator = intent.preferPublisherOrCreator)
                }
                val audiusDeferred = async { searchAudius(sanitized) }
                val archiveDeferred = async {
                    browseArchive(sanitized = sanitized, page = 1, sort = sort)
                }

                val modernItems = modernDeferred.await()
                val audiusItems = audiusDeferred.await()
                val archiveResult = archiveDeferred.await()

                val combined = (modernItems + audiusItems + archiveResult.items)
                    .distinctBy { it.identifier }

                val ranked = when (sort) {
                    OnlineSort.RELEVANT -> combined
                        .mapIndexedNotNull { index, item ->
                            val directScore = scoreOnlineMatch(
                                query = sanitized,
                                item = item,
                                preferPublisherOrCreator = intent.preferPublisherOrCreator
                            )
                            when {
                                directScore >= 0 -> item to directScore
                                // Pertahankan hasil YouTube Music/Piped/Invidious karena mesin pencari
                                // mengindeks deskripsi, kredit pencipta, & penerbit yang tidak selalu tertulis di judul.
                                item.identifier.startsWith("yt:") -> item to (24 - index.coerceAtMost(18))
                                else -> null
                            }
                        }
                        .sortedByDescending { it.second }
                        .map { it.first }
                    OnlineSort.POPULAR -> combined
                    OnlineSort.TERBARU -> (modernItems + archiveResult.items + audiusItems)
                        .distinctBy { it.identifier }
                }

                val finalItems = if (ranked.isNotEmpty()) ranked else combined
                OnlineBrowseResult(
                    items = finalItems,
                    total = maxOf(finalItems.size, archiveResult.total + modernItems.size + audiusItems.size),
                    page = safePage
                )
            }
        } else {
            browseArchive(sanitized = sanitized, page = safePage, sort = sort)
        }
    }

    private suspend fun searchModernMusicCatalog(
        query: String,
        preferPublisherOrCreator: Boolean = false
    ): List<OnlineTrack> {
        val ytmItems = withTimeoutOrNull(6000L) {
            searchYoutubeMusicWebRemix(query)
        }.orEmpty()
        if (ytmItems.size >= 8 && !preferPublisherOrCreator) return ytmItems.take(22)

        val pipedItems = withTimeoutOrNull(5500L) {
            searchPipedCatalog(query, includeAllFilter = preferPublisherOrCreator || ytmItems.size < 6)
        }.orEmpty()
        val mergedPrimary = (ytmItems + pipedItems).distinctBy { it.identifier }
        if (mergedPrimary.size >= 6) {
            return mergedPrimary.take(22)
        }

        val invidiousItems = withTimeoutOrNull(5500L) { searchInvidiousCatalog(query) }.orEmpty()
        return (mergedPrimary + invidiousItems)
            .distinctBy { it.identifier }
            .take(22)
    }

    private suspend fun searchYoutubeMusicWebRemix(query: String): List<OnlineTrack> = coroutineScope {
        val songsPayload = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20241106.01.00")
                    put("hl", "id")
                    put("gl", "ID")
                })
            })
            put("query", query)
            put("params", "EgWKAQIIAWoMEAMQBBAJEAoQBRAV")
        }.toString()

        val unfilteredPayload = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20241106.01.00")
                    put("hl", "id")
                    put("gl", "ID")
                })
            })
            put("query", query)
        }.toString()

        val headers = mapOf(
            "Origin" to "https://music.youtube.com",
            "Referer" to "https://music.youtube.com/"
        )

        val songsDeferred = async {
            val raw = httpPostJsonString(
                urlString = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false",
                jsonBody = songsPayload,
                headers = headers
            )
            parseYoutubeMusicSearchJson(raw)
        }
        val unfilteredDeferred = async {
            val raw = httpPostJsonString(
                urlString = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false",
                jsonBody = unfilteredPayload,
                headers = headers
            )
            parseYoutubeMusicSearchJson(raw)
        }

        val songResults = songsDeferred.await()
        val unfilteredResults = unfilteredDeferred.await()
        (songResults + unfilteredResults).distinctBy { it.identifier }
    }

    internal fun parseYoutubeMusicSearchJson(rawJson: String?): List<OnlineTrack> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val root = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return emptyList()
        val visitor = (root["responseContext"] as? JsonObject)?.stringOrNull("visitorData")?.trim()
        if (!visitor.isNullOrBlank()) {
            cachedVisitorData = visitor
        }
        val tracks = mutableListOf<OnlineTrack>()

        fun walkRenderers(node: JsonElement?) {
            when (node) {
                is JsonObject -> {
                    val itemRenderer = node["musicResponsiveListItemRenderer"] as? JsonObject
                    if (itemRenderer != null) {
                        parseYtmResponsiveItem(itemRenderer)?.let { tracks.add(it) }
                    }
                    for ((key, value) in node) {
                        if (key != "musicResponsiveListItemRenderer") {
                            walkRenderers(value)
                        }
                    }
                }
                is JsonArray -> {
                    for (element in node) {
                        walkRenderers(element)
                    }
                }
                else -> Unit
            }
        }

        walkRenderers(root)
        return tracks.distinctBy { it.identifier }
    }

    private fun parseYtmResponsiveItem(item: JsonObject): OnlineTrack? {
        val videoId = (item["playlistItemData"] as? JsonObject)?.stringOrNull("videoId")?.takeIf { it.isNotBlank() }
            ?: (item["overlay"] as? JsonObject)
                ?.let { it["musicItemThumbnailOverlayRenderer"] as? JsonObject }
                ?.let { it["content"] as? JsonObject }
                ?.let { it["musicPlayButtonRenderer"] as? JsonObject }
                ?.let { it["playNavigationEndpoint"] as? JsonObject }
                ?.let { it["watchEndpoint"] as? JsonObject }
                ?.stringOrNull("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: return null

        val flexColumns = item["flexColumns"] as? JsonArray ?: return null
        val title = (flexColumns.getOrNull(0) as? JsonObject)
            ?.let { it["musicResponsiveListItemFlexColumnRenderer"] as? JsonObject }
            ?.let { extractRunsText(it["text"] as? JsonObject) }
            ?.takeIf { it.isNotBlank() }
            ?: return null

        val subtitleParts = (flexColumns.getOrNull(1) as? JsonObject)
            ?.let { it["musicResponsiveListItemFlexColumnRenderer"] as? JsonObject }
            ?.let { extractRunsList(it["text"] as? JsonObject) }
            .orEmpty()

        val durationMs = subtitleParts
            .asReversed()
            .firstNotNullOfOrNull { parseClockDurationMs(it) }
            ?: 0L
        if (durationMs in 1L..39_999L) return null

        val ignoredLabels = setOf("lagu", "song", "video", "album", "ep", "single", "artis", "artist", "episode")
        val cleanMeta = subtitleParts.filter { part ->
            val p = part.trim()
            p.isNotBlank() &&
                p != "•" &&
                p != "·" &&
                p.lowercase() !in ignoredLabels &&
                parseClockDurationMs(p) == null &&
                !p.contains("ditonton", ignoreCase = true) &&
                !p.contains("views", ignoreCase = true) &&
                !p.contains("diputar", ignoreCase = true) &&
                !p.contains("plays", ignoreCase = true)
        }
        val extraColumnMeta = if (flexColumns.size > 2) {
            (flexColumns.getOrNull(2) as? JsonObject)
                ?.let { it["musicResponsiveListItemFlexColumnRenderer"] as? JsonObject }
                ?.let { extractRunsList(it["text"] as? JsonObject) }
                .orEmpty()
                .filter { p ->
                    p != "•" && p != "·" &&
                        p.lowercase() !in ignoredLabels &&
                        parseClockDurationMs(p) == null
                }
        } else emptyList()

        val primaryCreator = cleanMeta.firstOrNull().orEmpty().ifBlank { "Musik Terkini" }
        val splitPair = extractEmbeddedArtistTitlePair(title)
        val artist = if (splitPair != null && !splitPair.first.equals(primaryCreator, ignoreCase = true)) {
            splitPair.first
        } else {
            primaryCreator
        }
        val publisher = when {
            splitPair != null && !splitPair.first.equals(primaryCreator, ignoreCase = true) -> primaryCreator
            cleanMeta.size > 1 -> cleanMeta.drop(1).joinToString(" • ")
            extraColumnMeta.isNotEmpty() -> extraColumnMeta.joinToString(" • ")
            else -> primaryCreator.takeIf { it != "Musik Terkini" }
        }

        val thumbs = (item["thumbnail"] as? JsonObject)
            ?.let { it["musicThumbnailRenderer"] as? JsonObject }
            ?.let { it["thumbnail"] as? JsonObject }
            ?.let { it["thumbnails"] as? JsonArray }
        val rawThumb = thumbs?.let { arr ->
            (arr.lastOrNull() as? JsonObject)?.stringOrNull("url")
        }?.takeIf { it.startsWith("http") }
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val hiResThumb = rawThumb
            .replace(Regex("""=w\d+-h\d+[^&]*"""), "=w544-h544-l90-rj")

        return OnlineTrack(
            identifier = "yt:$videoId",
            title = title,
            artist = artist,
            publisher = publisher,
            artworkUrl = hiResThumb,
            streamUrl = null,
            fileName = "$videoId.m4a",
            durationMs = durationMs,
            bitrateKbps = 128,
            sourceLabel = "Lagu Penuh • Terkini"
        )
    }

    private fun extractEmbeddedArtistTitlePair(title: String): Pair<String, String>? {
        for (sep in listOf(" - ", " – ", " — ", " | ")) {
            val idx = title.indexOf(sep)
            if (idx in 2..(title.length - sep.length - 2)) {
                val left = title.substring(0, idx).trim()
                val right = title.substring(idx + sep.length).trim()
                if (left.isNotBlank() && right.isNotBlank()) {
                    return left to right
                }
            }
        }
        return null
    }

    private fun extractRunsText(textObj: JsonObject?): String {
        val runs = textObj?.get("runs") as? JsonArray
            ?: return textObj?.stringOrNull("simpleText").orEmpty().trim()
        return buildString {
            for (el in runs) {
                append((el as? JsonObject)?.stringOrNull("text").orEmpty())
            }
        }.trim()
    }

    private fun extractRunsList(textObj: JsonObject?): List<String> {
        val runs = textObj?.get("runs") as? JsonArray ?: return emptyList()
        return runs.mapNotNull { el ->
            (el as? JsonObject)?.stringOrNull("text")?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    private fun parseClockDurationMs(raw: String): Long? {
        val trimmed = raw.trim()
        val match = Regex("""^(\d{1,2}):(\d{2})(?::(\d{2}))?$""").matchEntire(trimmed) ?: return null
        val p1 = match.groupValues[1].toLongOrNull() ?: return null
        val p2 = match.groupValues[2].toLongOrNull() ?: return null
        val p3 = match.groupValues[3].toLongOrNull()
        val totalSec = if (p3 != null) p1 * 3600L + p2 * 60L + p3 else p1 * 60L + p2
        return totalSec * 1000L
    }

    private fun searchPipedCatalog(query: String, includeAllFilter: Boolean = false): List<OnlineTrack> {
        val filters = if (includeAllFilter) listOf("music_songs", "all") else listOf("music_songs")
        val collected = mutableListOf<OnlineTrack>()
        for (filter in filters) {
            for (base in healthyInstances(PIPED_INSTANCES)) {
                val url = "$base/search?q=${enc(query)}&filter=$filter"
                val body = httpGetString(url, connectMs = 3500, readMs = 5000)
                val parsed = parsePipedSearchJson(body)
                reportInstance(base, parsed.isNotEmpty())
                if (parsed.isNotEmpty()) {
                    collected.addAll(parsed)
                    break
                }
            }
        }
        return collected.distinctBy { it.identifier }
    }

    internal fun parsePipedSearchJson(rawJson: String?): List<OnlineTrack> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val root = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return emptyList()
        val items = root["items"] as? JsonArray ?: return emptyList()
        return items.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val itemType = obj.stringOrNull("type").orEmpty().trim().lowercase()
            if (itemType.isNotEmpty() && itemType != "stream") return@mapNotNull null
            val urlPath = obj.stringOrNull("url").orEmpty()
            val videoId = urlPath.substringAfter("v=", "").substringBefore("&").trim()
                .ifBlank { urlPath.substringAfterLast("/").trim() }
            if (videoId.length < 6) return@mapNotNull null
            val title = obj.stringOrNull("title")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val rawUploader = obj.stringOrNull("uploaderName").orEmpty().trim()
            val cleanUploader = rawUploader
                .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
                .ifBlank { "Musik Terkini" }
            val splitPair = extractEmbeddedArtistTitlePair(title)
            val artist = if (splitPair != null && !splitPair.first.equals(cleanUploader, ignoreCase = true)) {
                splitPair.first
            } else {
                cleanUploader
            }
            val publisher = cleanUploader.takeIf { it != "Musik Terkini" }
            val durationSec = obj.doubleOrNull("duration")?.toLong() ?: 0L
            if (durationSec in 1L..39L) return@mapNotNull null
            val thumb = obj.stringOrNull("thumbnail")?.takeIf { it.startsWith("http") }
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            OnlineTrack(
                identifier = "yt:$videoId",
                title = title,
                artist = artist,
                publisher = publisher,
                artworkUrl = thumb,
                streamUrl = null,
                fileName = "$videoId.m4a",
                durationMs = durationSec * 1000L,
                bitrateKbps = 128,
                sourceLabel = "Lagu Penuh • Terkini"
            )
        }.distinctBy { it.identifier }
    }

    private fun searchInvidiousCatalog(query: String): List<OnlineTrack> {
        for (base in healthyInstances(INVIDIOUS_INSTANCES)) {
            val url = "$base/api/v1/search?q=${enc(query)}&type=video"
            val body = httpGetString(url, connectMs = 3500, readMs = 5000)
            val parsed = parseInvidiousSearchJson(body)
            reportInstance(base, parsed.isNotEmpty())
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    internal fun parseInvidiousSearchJson(rawJson: String?): List<OnlineTrack> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val arr = runCatching { Json.parseToJsonElement(rawJson) as? JsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val videoId = obj.stringOrNull("videoId")?.trim()?.takeIf { it.length >= 6 } ?: return@mapNotNull null
            val title = obj.stringOrNull("title")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val cleanAuthor = obj.stringOrNull("author").orEmpty().trim()
                .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
                .ifBlank { "Musik Terkini" }
            val splitPair = extractEmbeddedArtistTitlePair(title)
            val artist = if (splitPair != null && !splitPair.first.equals(cleanAuthor, ignoreCase = true)) {
                splitPair.first
            } else {
                cleanAuthor
            }
            val publisher = cleanAuthor.takeIf { it != "Musik Terkini" }
            val durationSec = obj.doubleOrNull("lengthSeconds")?.toLong() ?: 0L
            if (durationSec in 1L..39L) return@mapNotNull null
            val thumbs = obj["videoThumbnails"] as? JsonArray
            val thumb = (thumbs?.firstOrNull() as? JsonObject)?.stringOrNull("url")?.takeIf { it.startsWith("http") }
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            OnlineTrack(
                identifier = "yt:$videoId",
                title = title,
                artist = artist,
                publisher = publisher,
                artworkUrl = thumb,
                streamUrl = null,
                fileName = "$videoId.m4a",
                durationMs = durationSec * 1000L,
                bitrateKbps = 128,
                sourceLabel = "Lagu Penuh • Terkini"
            )
        }.distinctBy { it.identifier }
    }

    private suspend fun resolveYoutubePlayableTrack(track: OnlineTrack): OnlineTrack? {
        val videoId = track.identifier.removePrefix("yt:").trim()
        if (videoId.isBlank()) return null

        val visitorData = withTimeoutOrNull(1800L) { ensureVisitorData() }

        return coroutineScope {
            val verifiedChannel = Channel<OnlineTrack>(Channel.UNLIMITED)
            val unverifiedBackup = java.util.concurrent.atomic.AtomicReference<OnlineTrack?>(null)

            val jobs = mutableListOf<kotlinx.coroutines.Job>()

            // 1. Direct YouTubei player clients (dipacu paralel dari IP perangkat agar URL tidak terkunci IP proxy)
            val ytClients = listOf(
                YoutubeiClientSpec(
                    name = "ANDROID_VR",
                    headerId = "28",
                    version = "1.60.19",
                    userAgent = "Dalvik/2.1.0 (Linux; U; Android 12; Quest 3 Build/SQ3A.220605.009.A1)",
                    endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                    androidSdk = 32,
                    deviceMake = "Oculus",
                    deviceModel = "Quest 3"
                ),
                YoutubeiClientSpec(
                    name = "IOS",
                    headerId = "5",
                    version = "19.45.4",
                    userAgent = "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X)",
                    endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                    deviceMake = "Apple",
                    deviceModel = "iPhone16,2",
                    osName = "iPhone",
                    osVersion = "18.1.0.22B83"
                ),
                YoutubeiClientSpec(
                    name = "ANDROID_MUSIC",
                    headerId = "21",
                    version = "7.29.52",
                    userAgent = "com.google.android.apps.youtube.music/7.29.52 (Linux; U; Android 14; en_US; Pixel 8 Build/AP2A.240905.003) gzip",
                    endpoint = "https://music.youtube.com/youtubei/v1/player?prettyPrint=false",
                    androidSdk = 34,
                    deviceMake = "Google",
                    deviceModel = "Pixel 8"
                ),
                YoutubeiClientSpec(
                    name = "ANDROID_TESTSUITE",
                    headerId = "30",
                    version = "1.9",
                    userAgent = "com.google.android.youtube/1.9 (Linux; U; Android 12) gzip",
                    endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                    androidSdk = 32
                ),
                YoutubeiClientSpec(
                    name = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
                    headerId = "85",
                    version = "2.0",
                    userAgent = "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.0) AppleWebKit/537.36",
                    endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                    embedUrl = "https://www.youtube.com/"
                )
            )

            ytClients.forEach { spec ->
                jobs += launch {
                    val candidate = fetchYoutubeiPlayerCandidate(videoId, track, spec, visitorData)
                        ?: return@launch
                    unverifiedBackup.compareAndSet(null, candidate)
                    val url = candidate.streamUrl ?: return@launch
                    if (probeAudioStreamUrl(url)) {
                        verifiedChannel.trySend(candidate)
                    }
                }
            }

            // 2. Cobalt sebagai resolver cadangan (sering lolos saat player YouTube menolak klien)
            jobs += launch {
                val candidate = fetchCobaltCandidate(videoId, track) ?: return@launch
                unverifiedBackup.compareAndSet(null, candidate)
                val url = candidate.streamUrl ?: return@launch
                if (probeAudioStreamUrl(url)) verifiedChannel.trySend(candidate)
            }

            // 3. Piped mirrors secara paralel (diurutkan berdasarkan skor keandalan)
            healthyInstances(PIPED_INSTANCES).forEach { base ->
                jobs += launch {
                    val raw = httpGetString("$base/streams/${enc(videoId)}", connectMs = 2600, readMs = 4000)
                        ?: run { reportInstance(base, false); return@launch }
                    reportInstance(base, true)
                    val candidate = parsePipedStreamResponse(raw, track) ?: return@launch
                    unverifiedBackup.compareAndSet(null, candidate)
                    val url = candidate.streamUrl ?: return@launch
                    if (probeAudioStreamUrl(url)) {
                        verifiedChannel.trySend(candidate)
                    }
                }
            }

            // 4. Invidious mirrors secara paralel (dukung proxy local=true maupun URL langsung jika proxy diblokir)
            healthyInstances(INVIDIOUS_INSTANCES).forEach { base ->
                jobs += launch {
                    val raw = httpGetString("$base/api/v1/videos/${enc(videoId)}", connectMs = 2600, readMs = 4000)
                        ?: run { reportInstance(base, false); return@launch }
                    reportInstance(base, true)
                    val proxyCandidate = parseInvidiousStreamResponse(raw, base, videoId, track)
                    if (proxyCandidate != null) {
                        unverifiedBackup.compareAndSet(null, proxyCandidate)
                        val proxyUrl = proxyCandidate.streamUrl
                        if (!proxyUrl.isNullOrBlank() && probeAudioStreamUrl(proxyUrl)) {
                            verifiedChannel.trySend(proxyCandidate)
                            return@launch
                        }
                    }
                    val directCandidate = parseInvidiousDirectStreamFallback(raw, track)
                    if (directCandidate != null) {
                        unverifiedBackup.compareAndSet(null, directCandidate)
                        val directUrl = directCandidate.streamUrl
                        if (!directUrl.isNullOrBlank() && probeAudioStreamUrl(directUrl)) {
                            verifiedChannel.trySend(directCandidate)
                        }
                    }
                }
            }

            val allDoneAwaiter = launch {
                jobs.forEach { it.join() }
                verifiedChannel.close()
            }

            val winner = withTimeoutOrNull(6500L) {
                verifiedChannel.receiveCatching().getOrNull()
            } ?: unverifiedBackup.get()?.takeIf { candidate ->
                candidate.streamUrl?.let(::probeAudioStreamUrl) == true
            }

            allDoneAwaiter.cancel()
            jobs.forEach { it.cancel() }
            verifiedChannel.close()
            winner
        }
    }

    private data class YoutubeiClientSpec(
        val name: String,
        val headerId: String,
        val version: String,
        val userAgent: String,
        val endpoint: String,
        val androidSdk: Int? = null,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val osName: String? = null,
        val osVersion: String? = null,
        val embedUrl: String? = null
    )

    private fun ensureVisitorData(): String? {
        cachedVisitorData?.takeIf { it.isNotBlank() }?.let { return it }
        val payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "ANDROID_MUSIC")
                    put("clientVersion", "7.29.52")
                    put("hl", "id")
                    put("gl", "ID")
                }
            }
        }.toString()
        val raw = httpPostJsonString(
            urlString = "https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false",
            jsonBody = payload,
            headers = mapOf(
                "X-YouTube-Client-Name" to "21",
                "X-YouTube-Client-Version" to "7.29.52"
            )
        )
        val parsed = raw?.let { runCatching { Json.parseToJsonElement(it) as? JsonObject }.getOrNull() }
        val visitor = (parsed?.get("responseContext") as? JsonObject)?.stringOrNull("visitorData")?.trim()
            ?.takeIf { it.isNotBlank() }
        if (visitor != null) {
            cachedVisitorData = visitor
        }
        return visitor
    }

    /** Resolver cadangan via Cobalt: mengembalikan URL audio langsung dari video YouTube. */
    private fun fetchCobaltCandidate(videoId: String, track: OnlineTrack): OnlineTrack? {
        val body = buildJsonObject {
            put("url", "https://www.youtube.com/watch?v=$videoId")
            put("videoQuality", "144")
            put("downloadMode", "auto")
        }.toString()
        val raw = httpPostJsonString(urlString = "https://api.cobalt.tools/", jsonBody = body)
            ?: return null
        val obj = runCatching { Json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: return null
        val status = obj.stringOrNull("status")
        val directUrl = obj.stringOrNull("url")
            ?.takeIf { it.startsWith("http") }
        val pickerUrl = (obj["picker"] as? JsonArray)
            ?.mapNotNull { el ->
                (el as? JsonObject)?.let { item ->
                    val type = item.stringOrNull("type").orEmpty()
                    val url = item.stringOrNull("url")?.takeIf { it.startsWith("http") } ?: return@let null
                    url to type
                }
            }
            ?.let { entries ->
                entries.firstOrNull { (_, type) -> type.contains("audio", ignoreCase = true) }?.first
                    ?: entries.firstOrNull()?.first
            }
        val streamUrl = when (status) {
            "success", "tunnel", "picker" -> directUrl ?: pickerUrl
            else -> null
        } ?: return null
        return track.copy(streamUrl = streamUrl, bitrateKbps = 128)
    }

    private fun fetchYoutubeiPlayerCandidate(
        videoId: String,
        track: OnlineTrack,
        spec: YoutubeiClientSpec,
        visitorData: String?
    ): OnlineTrack? {
        val body = buildJsonObject {
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", spec.name)
                    put("clientVersion", spec.version)
                    put("hl", "id")
                    put("gl", "ID")
                    if (!visitorData.isNullOrBlank()) put("visitorData", visitorData)
                    spec.androidSdk?.let { put("androidSdkVersion", it) }
                    spec.deviceMake?.let { put("deviceMake", it) }
                    spec.deviceModel?.let { put("deviceModel", it) }
                    spec.osName?.let { put("osName", it) }
                    spec.osVersion?.let { put("osVersion", it) }
                }
                spec.embedUrl?.let { embed ->
                    putJsonObject("thirdParty") {
                        put("embedUrl", embed)
                    }
                }
            }
        }.toString()

        val headers = buildMap {
            put("User-Agent", spec.userAgent)
            put("X-YouTube-Client-Name", spec.headerId)
            put("X-YouTube-Client-Version", spec.version)
            put("Origin", if (spec.endpoint.contains("music.youtube.com")) "https://music.youtube.com" else "https://www.youtube.com")
            if (!visitorData.isNullOrBlank()) {
                put("X-Goog-Visitor-Id", visitorData)
            }
        }
        val raw = httpPostJsonString(
            urlString = spec.endpoint,
            jsonBody = body,
            headers = headers
        ) ?: return null
        return parseYoutubeiPlayerResponse(raw, track)
    }

    internal fun parseYoutubeiPlayerResponse(rawJson: String?, track: OnlineTrack): OnlineTrack? {
        if (rawJson.isNullOrBlank()) return null
        val root = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val streamingData = root["streamingData"] as? JsonObject ?: return null

        val playStatus = (root["playabilityStatus"] as? JsonObject)?.stringOrNull("status")?.uppercase()
        if (playStatus in setOf("ERROR", "UNPLAYABLE", "LOGIN_REQUIRED", "CONTENT_CHECK_REQUIRED")) {
            val hasAdaptive = (streamingData["adaptiveFormats"] as? JsonArray)?.isNotEmpty() == true
            val hasFormats = (streamingData["formats"] as? JsonArray)?.isNotEmpty() == true
            if (!hasAdaptive && !hasFormats) return null
        }

        var bestUrl: String? = null
        var bestScore = Int.MIN_VALUE
        var bestBitrate = 128

        fun evaluateFormats(array: JsonArray?, requireAudioMime: Boolean, baseBonus: Int) {
            if (array == null) return
            for (el in array) {
                val f = el as? JsonObject ?: continue
                val mime = f.stringOrNull("mimeType").orEmpty().lowercase()
                if (requireAudioMime && !mime.startsWith("audio/")) continue
                if (!requireAudioMime && !mime.startsWith("audio/") && !mime.contains("video/mp4")) continue
                val url = f.stringOrNull("url")?.takeIf { it.startsWith("http") } ?: continue
                val bitrate = f.doubleOrNull("bitrate")?.toInt() ?: 0
                val mimeScore = when {
                    mime.startsWith("audio/mp4") -> 400
                    mime.startsWith("audio/") -> 280
                    else -> 80 // fallback progresif MP4 (audio+video, diputar mulus oleh ExoPlayer)
                }
                val score = baseBonus + mimeScore + (bitrate / 1000).coerceIn(0, 220)
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = url
                    bestBitrate = (bitrate / 1000).coerceAtLeast(96)
                }
            }
        }

        evaluateFormats(streamingData["adaptiveFormats"] as? JsonArray, requireAudioMime = true, baseBonus = 200)
        if (bestUrl == null) {
            evaluateFormats(streamingData["formats"] as? JsonArray, requireAudioMime = false, baseBonus = 0)
        }

        val finalUrl = bestUrl ?: return null
        val lenSec = (root["videoDetails"] as? JsonObject)?.stringOrNull("lengthSeconds")?.toLongOrNull() ?: 0L
        val durMs = if (lenSec > 0L) lenSec * 1000L else track.durationMs
        return track.copy(streamUrl = finalUrl, durationMs = durMs, bitrateKbps = bestBitrate)
    }

    internal fun parsePipedStreamResponse(rawJson: String, track: OnlineTrack): OnlineTrack? {
        val obj = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val audioStreams = obj["audioStreams"] as? JsonArray ?: return null
        var bestUrl: String? = null
        var bestScore = Int.MIN_VALUE
        var bestBitrate = 128

        for (el in audioStreams) {
            val s = el as? JsonObject ?: continue
            val url = s.stringOrNull("url")?.takeIf { it.startsWith("http") } ?: continue
            val mime = s.stringOrNull("mimeType").orEmpty().lowercase()
            val bitrate = s.doubleOrNull("bitrate")?.toInt() ?: 0
            val mimeScore = when {
                mime.contains("audio/mp4") || mime.contains("m4a") -> 400
                mime.contains("audio/webm") || mime.contains("opus") -> 250
                else -> 100
            }
            val bitrateScore = (bitrate / 1000).coerceIn(0, 220)
            val score = mimeScore + bitrateScore
            if (score > bestScore) {
                bestScore = score
                bestUrl = url
                bestBitrate = (bitrate / 1000).coerceAtLeast(96)
            }
        }
        val finalUrl = bestUrl ?: return null
        val durSec = obj.doubleOrNull("duration")?.toLong() ?: 0L
        val durMs = if (durSec > 0L) durSec * 1000L else track.durationMs
        return track.copy(
            streamUrl = finalUrl,
            durationMs = durMs,
            bitrateKbps = bestBitrate
        )
    }

    internal fun parseInvidiousStreamResponse(
        rawJson: String,
        instanceBase: String,
        videoId: String,
        track: OnlineTrack
    ): OnlineTrack? {
        val obj = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val formats = obj["adaptiveFormats"] as? JsonArray ?: return null
        var bestUrl: String? = null
        var bestItag: String? = null
        var bestScore = Int.MIN_VALUE
        var bestBitrate = 128

        for (el in formats) {
            val f = el as? JsonObject ?: continue
            val type = f.stringOrNull("type").orEmpty().lowercase()
            if (!type.startsWith("audio/")) continue
            val url = f.stringOrNull("url")?.takeIf { it.startsWith("http") } ?: continue
            val itag = f.stringOrNull("itag")?.takeIf { it.isNotBlank() }
            val bitrate = f.stringOrNull("bitrate")?.toIntOrNull() ?: f.doubleOrNull("bitrate")?.toInt() ?: 0
            val mimeScore = when {
                type.contains("audio/mp4") -> 400
                type.contains("audio/webm") -> 250
                else -> 100
            }
            val score = mimeScore + (bitrate / 1000).coerceIn(0, 220)
            if (score > bestScore) {
                bestScore = score
                bestUrl = url
                bestItag = itag
                bestBitrate = (bitrate / 1000).coerceAtLeast(96)
            }
        }
        val chosenUrl = bestItag?.let { "$instanceBase/latest_version?id=${enc(videoId)}&itag=${enc(it)}&local=true" }
            ?: bestUrl
            ?: return null
        val durSec = obj.doubleOrNull("lengthSeconds")?.toLong() ?: 0L
        val durMs = if (durSec > 0L) durSec * 1000L else track.durationMs
        return track.copy(
            streamUrl = chosenUrl,
            durationMs = durMs,
            bitrateKbps = bestBitrate
        )
    }

    private fun parseInvidiousDirectStreamFallback(rawJson: String, track: OnlineTrack): OnlineTrack? {
        val obj = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val adaptive = obj["adaptiveFormats"] as? JsonArray
        val progressive = obj["formatStreams"] as? JsonArray
        var bestUrl: String? = null
        var bestScore = Int.MIN_VALUE
        var bestBitrate = 128

        for (el in (adaptive ?: JsonArray(emptyList()))) {
            val f = el as? JsonObject ?: continue
            val type = f.stringOrNull("type").orEmpty().lowercase()
            if (!type.startsWith("audio/")) continue
            val url = f.stringOrNull("url")?.takeIf { it.startsWith("http") } ?: continue
            val bitrate = f.stringOrNull("bitrate")?.toIntOrNull() ?: f.doubleOrNull("bitrate")?.toInt() ?: 0
            val score = (if (type.contains("audio/mp4")) 400 else 250) + (bitrate / 1000).coerceIn(0, 220)
            if (score > bestScore) {
                bestScore = score
                bestUrl = url
                bestBitrate = (bitrate / 1000).coerceAtLeast(96)
            }
        }
        if (bestUrl == null && progressive != null) {
            for (el in progressive) {
                val f = el as? JsonObject ?: continue
                val url = f.stringOrNull("url")?.takeIf { it.startsWith("http") } ?: continue
                bestUrl = url
                break
            }
        }
        val finalUrl = bestUrl ?: return null
        val durSec = obj.doubleOrNull("lengthSeconds")?.toLong() ?: 0L
        val durMs = if (durSec > 0L) durSec * 1000L else track.durationMs
        return track.copy(streamUrl = finalUrl, durationMs = durMs, bitrateKbps = bestBitrate)
    }

    private fun probeAudioStreamUrl(urlString: String): Boolean = runCatching {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2_200
            readTimeout = 2_500
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Range", "bytes=0-1")
            setRequestProperty("User-Agent", "Kyoutify-Android/1.0")
        }
        try {
            val code = connection.responseCode
            val ct = connection.contentType.orEmpty().lowercase()
            code in 200..299 && !ct.contains("text/html")
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(false)

    private fun fetchAudiusTrending(): List<OnlineTrack> {
        val url = "https://api.audius.co/v1/tracks/trending?app_name=$AUDIUS_APP_NAME&limit=12"
        return parseAudiusTrackArray(httpGetString(url), queryFilter = "")
    }

    private fun searchAudius(query: String): List<OnlineTrack> {
        val directUrl = "https://api.audius.co/v1/tracks/search?query=${enc(query)}&app_name=$AUDIUS_APP_NAME"
        val directTracks = parseAudiusTrackArray(httpGetString(directUrl), queryFilter = query).take(12)
        if (directTracks.size >= 6) return directTracks

        // Tambahan: cari pembuat/penerbit lagu via /users/search lalu ambil karya mereka
        val usersUrl = "https://api.audius.co/v1/users/search?query=${enc(query)}&app_name=$AUDIUS_APP_NAME"
        val userRaw = httpGetString(usersUrl, connectMs = 3500, readMs = 5000)
        val creatorIds = parseAudiusUserIds(userRaw).take(2)
        val creatorTracks = creatorIds.flatMap { uid ->
            val tracksUrl = "https://api.audius.co/v1/users/${pathSegment(uid)}/tracks?app_name=$AUDIUS_APP_NAME&limit=6"
            parseAudiusTrackArray(httpGetString(tracksUrl, connectMs = 3500, readMs = 5000), queryFilter = "")
        }
        return (directTracks + creatorTracks).distinctBy { it.identifier }.take(14)
    }

    private fun parseAudiusUserIds(rawJson: String?): List<String> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val rootObj = runCatching {
            kotlinx.serialization.json.Json.parseToJsonElement(rawJson) as? kotlinx.serialization.json.JsonObject
        }.getOrNull() ?: return emptyList()
        val data = rootObj["data"] as? kotlinx.serialization.json.JsonArray ?: return emptyList()
        return data.mapNotNull { el ->
            (el as? kotlinx.serialization.json.JsonObject)?.stringOrNull("id")?.takeIf { it.isNotBlank() }
        }
    }

    internal fun parseAudiusTrackArray(rawJson: String?, queryFilter: String): List<OnlineTrack> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val rootObj = runCatching {
            kotlinx.serialization.json.Json.parseToJsonElement(rawJson) as? kotlinx.serialization.json.JsonObject
        }.getOrNull() ?: return emptyList()
        val data = rootObj["data"] as? kotlinx.serialization.json.JsonArray ?: return emptyList()

        return data.mapNotNull { element ->
            val obj = element as? kotlinx.serialization.json.JsonObject ?: return@mapNotNull null
            if (obj.boolOrNull("is_delete") == true) return@mapNotNull null
            if (obj.boolOrNull("is_streamable") == false) return@mapNotNull null

            val trackId = obj.stringOrNull("id")?.trim()?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val title = obj.stringOrNull("title")?.trim()?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val userObj = obj["user"] as? kotlinx.serialization.json.JsonObject
            val userName = userObj?.stringOrNull("name")?.trim().orEmpty()
            val userHandle = userObj?.stringOrNull("handle")?.trim().orEmpty()
            val artist = userName.ifBlank { userHandle }.ifBlank { "Artis Audius" }

            val description = obj.stringOrNull("description").orEmpty()
            val tags = obj.stringOrNull("tags").orEmpty()
            val extractedPublisher = extractAudiusCreditOrPublisher(description)
                ?: listOfNotNull(
                    userName.takeIf { it.isNotBlank() },
                    userHandle.takeIf { it.isNotBlank() && !it.equals(userName, ignoreCase = true) }?.let { "@$it" }
                ).joinToString(" • ").takeIf { it.isNotBlank() }

            val durationSec = obj.doubleOrNull("duration") ?: 0.0
            if (durationSec > 0.0 && durationSec < 15.0) return@mapNotNull null
            val durationMs = (durationSec * 1000.0).toLong().coerceAtLeast(0L)

            val artworkObj = obj["artwork"] as? kotlinx.serialization.json.JsonObject
            val artworkUrl = artworkObj?.let { art ->
                art.stringOrNull("480x480")?.takeIf { it.startsWith("http") }
                    ?: art.stringOrNull("150x150")?.takeIf { it.startsWith("http") }
                    ?: art.stringOrNull("1000x1000")?.takeIf { it.startsWith("http") }
            }

            val streamUrl = obj.stringOrNull("stream_url")?.trim()
                ?.takeIf { it.startsWith("http") }
                ?: "https://api.audius.co/v1/tracks/${pathSegment(trackId)}/stream?app_name=$AUDIUS_APP_NAME"

            val candidate = OnlineTrack(
                identifier = "audius:$trackId",
                title = title,
                artist = artist,
                publisher = extractedPublisher,
                artworkUrl = artworkUrl,
                streamUrl = streamUrl,
                fileName = "$trackId.mp3",
                durationMs = durationMs,
                bitrateKbps = 320,
                sourceLabel = "Lagu Penuh • Audius"
            )
            val metaMatched = queryFilter.isBlank() ||
                scoreOnlineMatch(queryFilter, candidate) >= 0 ||
                (userHandle.isNotBlank() && LibrarySearchAndM3u.fuzzyMatchScore(queryFilter, userHandle) >= 0) ||
                (description.isNotBlank() && description.contains(queryFilter, ignoreCase = true)) ||
                (tags.isNotBlank() && tags.contains(queryFilter, ignoreCase = true))
            if (metaMatched) candidate else null
        }.distinctBy { it.identifier }
    }

    private fun extractAudiusCreditOrPublisher(description: String): String? {
        if (description.isBlank()) return null
        val match = Regex(
            """(?:published\s+by|label|penerbit|prod\.?\s*by|produced\s+by|written\s+by|pencipta)\s*[:\-]?\s*([^\n\r,;]{2,48})""",
            RegexOption.IGNORE_CASE
        ).find(description)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun kotlinx.serialization.json.JsonObject.stringOrNull(key: String): String? {
        val prim = this[key] as? kotlinx.serialization.json.JsonPrimitive ?: return null
        return if (prim is kotlinx.serialization.json.JsonNull) null else prim.content
    }

    private fun kotlinx.serialization.json.JsonObject.boolOrNull(key: String): Boolean? {
        val prim = this[key] as? kotlinx.serialization.json.JsonPrimitive ?: return null
        return prim.content.toBooleanStrictOrNull()
    }

    private fun kotlinx.serialization.json.JsonObject.doubleOrNull(key: String): Double? {
        val prim = this[key] as? kotlinx.serialization.json.JsonPrimitive ?: return null
        return prim.content.toDoubleOrNull()
    }

    private fun browseArchive(
        sanitized: String,
        page: Int,
        sort: OnlineSort
    ): OnlineBrowseResult {
        val query = if (sanitized.isEmpty()) {
            "mediatype:audio AND (collection:audio_music OR collection:netlabels OR collection:etree) AND NOT collection:(librivoxaudio OR audio_bookspoetry OR oldtimeradio OR podcasts)"
        } else {
            val words = sanitized
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() && it.uppercase() !in setOf("AND", "OR", "NOT") }
            val termExpr = if (words.size <= 1) {
                val w = words.firstOrNull().orEmpty()
                "title:(\"$w\")^7 OR title:($w*)^5 OR creator:(\"$w\")^5 OR creator:($w*)^3 OR publisher:(\"$w\")^5 OR publisher:($w*)^3 OR contributor:(\"$w\")^4"
            } else {
                val phrase = words.joinToString(" ")
                val allInTitle = words.joinToString(" AND ") { "title:($it)" }
                val allInCreator = words.joinToString(" AND ") { "creator:($it)" }
                val allInPublisher = words.joinToString(" AND ") { "(publisher:($it) OR contributor:($it))" }
                val allInAnyMeta = words.joinToString(" AND ") { w ->
                    "(title:($w) OR creator:($w) OR publisher:($w) OR contributor:($w))"
                }
                "title:(\"$phrase\")^8 OR ($allInTitle)^6 OR ($allInCreator)^5 OR ($allInPublisher)^5 OR ($allInAnyMeta)^3"
            }
            "mediatype:audio AND (collection:audio_music OR collection:netlabels OR collection:etree OR subject:music) AND NOT mediatype:collection AND NOT collection:(librivoxaudio OR audio_bookspoetry OR oldtimeradio OR podcasts OR newsandpublicaffairs OR spiritualityandreligion) AND ($termExpr)"
        }

        val url = buildString {
            append("https://archive.org/advancedsearch.php?q=").append(enc(query))
            append("&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=publisher&fl[]=contributor&fl[]=year")
            if (sort.value.isNotBlank()) {
                append("&sort[]=").append(enc(sort.value))
            }
            append("&rows=").append(PAGE_SIZE)
            append("&page=").append(page)
            append("&output=json")
        }
        val root = httpGetString(url)?.let { runCatching { JSONObject(it) }.getOrNull() }
            ?: return OnlineBrowseResult(emptyList(), 0, page)
        val response = root.optJSONObject("response")
            ?: return OnlineBrowseResult(emptyList(), 0, page)
        val docs = response.optJSONArray("docs") ?: JSONArray()
        val rawItems = (0 until docs.length()).mapNotNull { index ->
            val doc = docs.optJSONObject(index) ?: return@mapNotNull null
            val identifier = doc.optString("identifier").takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val title = cleanArchiveTitle(
                doc.optString("title").takeIf { it.isNotBlank() } ?: identifier.replace('_', ' ')
            )
            val artist = jsonText(doc.opt("creator")).ifBlank { "Internet Archive" }
            val publisher = jsonText(doc.opt("publisher"))
                .ifBlank { jsonText(doc.opt("contributor")) }
                .takeIf { it.isNotBlank() }
            OnlineTrack(
                identifier = identifier,
                title = title,
                artist = artist,
                publisher = publisher,
                artworkUrl = "https://archive.org/services/img/$identifier",
                sourceLabel = "Lagu Penuh • Archive"
            )
        }.distinctBy { it.identifier }

        val items = if (sanitized.isNotEmpty()) {
            val strictMatches = rawItems.mapNotNull { item ->
                val score = scoreOnlineMatch(sanitized, item)
                if (score >= 0) item to score else null
            }
            if (sort == OnlineSort.RELEVANT) {
                strictMatches.sortedByDescending { it.second }.map { it.first }
            } else {
                strictMatches.map { it.first }
            }
        } else {
            rawItems
        }

        return OnlineBrowseResult(
            items = items,
            total = if (sanitized.isNotEmpty()) items.size else response.optInt("numFound", items.size),
            page = page
        )
    }

    internal fun scoreOnlineMatch(
        query: String,
        item: OnlineTrack,
        preferPublisherOrCreator: Boolean = false
    ): Int {
        if (query.isBlank()) return 0
        val titleMatch = LibrarySearchAndM3u.fuzzyMatchScore(query, item.title)
        val artistMatch = if (item.artist.equals("Internet Archive", ignoreCase = true) ||
            item.artist.equals("Artis Audius", ignoreCase = true) ||
            item.artist.equals("Musik Terkini", ignoreCase = true)
        ) -1 else LibrarySearchAndM3u.fuzzyMatchScore(query, item.artist)
        val publisherMatch = item.publisher
            ?.takeIf { it.isNotBlank() }
            ?.let { LibrarySearchAndM3u.fuzzyMatchScore(query, it) }
            ?: -1
        val combinedMeta = listOfNotNull(item.title, item.artist, item.publisher).joinToString(" ")
        val combinedMatch = LibrarySearchAndM3u.fuzzyMatchScore(query, combinedMeta)
        val artistWeight = if (preferPublisherOrCreator) 42 else 30
        val publisherWeight = if (preferPublisherOrCreator) 48 else 32
        val best = maxOf(
            if (titleMatch >= 0) titleMatch + 45 else -1,
            if (artistMatch >= 0) artistMatch + artistWeight else -1,
            if (publisherMatch >= 0) publisherMatch + publisherWeight else -1,
            combinedMatch
        )
        if (best < 0) return -1
        val modernBonus = if (item.identifier.startsWith("yt:")) 22 else 0
        val directBonus = if (item.streamUrl != null) 20 else 0
        val fullDurationBonus = if (item.durationMs >= 60_000L) 10 else 0
        return best + modernBonus + directBonus + fullDurationBonus
    }

    /** Ambil berkas audio yang dapat diputar dari item katalog tanpa merusak nama lagu yang diklik. */
    suspend fun resolvePlayableFiles(track: OnlineTrack): List<OnlineTrack> =
        withContext(Dispatchers.IO) {
            if (!track.streamUrl.isNullOrBlank()) {
                return@withContext listOf(track)
            }

            if (track.identifier.startsWith("yt:")) {
                cachedResolvedStream(track)?.let { return@withContext listOf(it) }
                val resolved = resolveYoutubePlayableTrack(track)
                if (resolved?.isPlayable == true) {
                    cacheResolvedStream(resolved)
                    return@withContext listOf(resolved)
                }
                val fallback = findPlayableFallbackFromOpenCatalogs(track)
                if (fallback?.isPlayable == true) {
                    cacheResolvedStream(fallback)
                    return@withContext listOf(fallback)
                }
                return@withContext emptyList()
            }

            val metadata = fetchMetadata(track.identifier) ?: return@withContext emptyList()
            val info = metadata.optJSONObject("metadata")
            val metaArtist = jsonText(info?.opt("creator"))
                .ifBlank { jsonText(info?.opt("artist")) }
                .ifBlank { track.artist }
                .ifBlank { "Internet Archive" }
            val resolvedArtist = if (track.artist.isNotBlank() &&
                !track.artist.equals("Internet Archive", ignoreCase = true)
            ) {
                track.artist
            } else {
                metaArtist
            }
            val files = metadata.optJSONArray("files") ?: return@withContext emptyList()

            val encodedId = pathSegment(track.identifier)
            val embeddedCoverUrl = findBestArchiveCoverUrl(files, encodedId) ?: track.artworkUrl

            data class CandidateAudio(
                val stem: String,
                val preference: Int,
                val onlineTrack: OnlineTrack
            )

            val allCandidates = (0 until files.length()).mapNotNull { index ->
                val file = files.optJSONObject(index) ?: return@mapNotNull null
                val name = file.optString("name").takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val extension = name.substringAfterLast('.', "").lowercase()
                val preference = when (extension) {
                    "mp3" -> 0
                    "m4a", "aac" -> 1
                    "ogg", "oga", "opus" -> 2
                    "wav" -> 3
                    "flac" -> 4
                    "m4b", "mp2" -> 5
                    "webm", "mp4" -> 6
                    else -> return@mapNotNull null
                }
                val durationSec = file.optString("length").toDoubleOrNull() ?: 0.0
                val encodedName = pathSegment(name)
                val downloadUrl = "https://archive.org/download/$encodedId/$encodedName"
                val rawFileTitle = file.optString("title").trim()
                val rawStem = name.substringBeforeLast('.')
                    .lowercase()
                    .replace(Regex("""_(64kb|128kb|192kb|256kb|320kb|vbr|mp3)$"""), "")
                val cleanSubTitle = resolveSubTrackTitle(
                    clickedTitle = track.title,
                    rawFileTitle = rawFileTitle,
                    rawFileName = name
                )
                CandidateAudio(
                    stem = rawStem,
                    preference = preference,
                    onlineTrack = OnlineTrack(
                        identifier = track.identifier,
                        title = cleanSubTitle,
                        artist = resolvedArtist,
                        publisher = track.publisher,
                        artworkUrl = embeddedCoverUrl,
                        streamUrl = downloadUrl,
                        fileName = name,
                        durationMs = (durationSec * 1000L).toLong(),
                        bitrateKbps = file.optString("bitrate").toIntOrNull() ?: 0,
                        sourceLabel = track.sourceLabel
                    )
                )
            }

            val deduped = allCandidates
                .groupBy { it.stem }
                .values
                .mapNotNull { group -> group.minByOrNull { it.preference }?.onlineTrack }
                .sortedBy { it.fileName.orEmpty() }

            if (deduped.isEmpty()) {
                emptyList()
            } else if (deduped.size == 1) {
                listOf(deduped.first().copy(title = track.title, artist = resolvedArtist))
            } else if (track.fileName != null) {
                val preferred = deduped.filter { it.fileName == track.fileName }
                preferred + deduped.filterNot { it.fileName == track.fileName }
            } else {
                deduped
            }
        }

    /**
     * Memastikan pemutaran berurutan / "Putar Berurutan" selalu membentuk antrean multi-lagu nyata:
     * jika item hanya berisi 1 lagu, otomatis lanjutkan dengan hasil pencarian lain setelahnya.
     */
    suspend fun resolveQueueFromCatalog(
        target: OnlineTrack,
        catalog: List<OnlineTrack>,
        maxQueueSize: Int = 12
    ): List<OnlineTrack> = withContext(Dispatchers.IO) {
        val targetFiles = resolvePlayableFiles(target).filter { it.isPlayable }
        if (targetFiles.isEmpty()) return@withContext emptyList()
        if (targetFiles.size > 1) return@withContext targetFiles

        val startIdx = catalog.indexOfFirst { it.identifier == target.identifier }
        val following = if (startIdx >= 0) {
            catalog.drop(startIdx + 1)
        } else {
            catalog.filterNot { it.identifier == target.identifier }
        }.take(maxQueueSize - 1)

        if (following.isEmpty()) return@withContext targetFiles

        val resolvedRest = coroutineScope {
            following.map { item ->
                async {
                    withTimeoutOrNull(4500L) {
                        resolveSingle(item)
                    }
                }
            }.awaitAll()
                .filterNotNull()
                .filter { it.isPlayable }
        }
        targetFiles + resolvedRest
    }

    suspend fun resolveSingle(track: OnlineTrack): OnlineTrack? =
        resolvePlayableFiles(track).firstOrNull()

    private suspend fun findPlayableFallbackFromOpenCatalogs(track: OnlineTrack): OnlineTrack? {
        val cleanTitle = track.title
            .replace(Regex("""\([^)]*\)|\[[^]]*]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val artistPart = track.artist.takeUnless {
            it.isBlank() || it.equals("Musik Terkini", ignoreCase = true)
        }.orEmpty()
        // Coba beberapa variasi-query agar lagu Indonesia dengan judul panjang/feat. tetap ketemu.
        val queries = LinkedHashSet<String>()
        listOf(
            "$cleanTitle $artistPart",
            cleanTitle,
            "$artistPart $cleanTitle",
            artistPart
        )
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter { it.length >= 3 }
            .forEach(queries::add)
        if (queries.isEmpty()) return null

        var bestAudius: Pair<OnlineTrack, Int>? = null
        var bestArchive: Pair<OnlineTrack, Int>? = null

        for (query in queries.take(3)) {
            runCatching { searchAudius(query) }.getOrDefault(emptyList())
                .filter { !it.streamUrl.isNullOrBlank() }
                .forEach { candidate ->
                    val score = scoreOnlineMatch(query, candidate)
                    val current = bestAudius
                    if (score >= 40 && (current == null || score > current.second)) {
                        bestAudius = candidate to score
                    }
                }

            runCatching {
                browseArchive(sanitized = query, page = 1, sort = OnlineSort.RELEVANT).items
            }.getOrDefault(emptyList())
                .forEach { candidate ->
                    val score = scoreOnlineMatch(query, candidate)
                    val current = bestArchive
                    if (score >= 45 && (current == null || score > current.second)) {
                        bestArchive = candidate to score
                    }
                }

            if ((bestAudius?.second ?: 0) >= 75) break
        }

        bestAudius?.first?.let { audius ->
            return audius.copy(
                title = track.title,
                artist = track.artist.ifBlank { audius.artist },
                artworkUrl = track.artworkUrl ?: audius.artworkUrl
            )
        }

        val archiveBest = bestArchive?.first ?: return null
        val resolvedArchive = resolvePlayableFiles(archiveBest).firstOrNull { it.isPlayable } ?: return null
        return resolvedArchive.copy(
            title = track.title,
            artist = track.artist.ifBlank { resolvedArchive.artist },
            artworkUrl = track.artworkUrl ?: resolvedArchive.artworkUrl
        )
    }

    private fun findBestArchiveCoverUrl(files: JSONArray, encodedId: String): String? {
        val candidates = mutableListOf<Pair<String, Int>>()
        for (i in 0 until files.length()) {
            val file = files.optJSONObject(i) ?: continue
            val name = file.optString("name").takeIf { it.isNotBlank() } ?: continue
            val lower = name.lowercase()
            if (!lower.endsWith(".jpg") && !lower.endsWith(".jpeg") && !lower.endsWith(".png")) {
                continue
            }
            if (lower.contains("_thumb") || lower.contains("__ia_thumb")) continue
            val priority = when {
                lower.contains("cover") || lower.contains("front") || lower.contains("folder") -> 3
                lower.contains("album") || lower.contains("art") -> 2
                else -> 1
            }
            candidates.add(name to priority)
        }
        val bestName = candidates.maxByOrNull { it.second }?.first ?: return null
        return "https://archive.org/download/$encodedId/${pathSegment(bestName)}"
    }

    private fun resolveSubTrackTitle(
        clickedTitle: String,
        rawFileTitle: String,
        rawFileName: String
    ): String {
        val fromFileTitle = cleanArchiveTitle(rawFileTitle)
        if (fromFileTitle.isNotBlank() && !isGenericAudioLabel(fromFileTitle)) {
            return fromFileTitle
        }
        val fromFileName = cleanArchiveTitle(rawFileName.substringBeforeLast('.').replace('_', ' '))
        if (fromFileName.isNotBlank() && !isGenericAudioLabel(fromFileName)) {
            return fromFileName
        }
        return clickedTitle
    }

    private fun isGenericAudioLabel(text: String): Boolean {
        val norm = text.trim().lowercase()
        return norm.isBlank() ||
            norm in setOf("audio", "track", "song", "untitled", "unknown", "music", "recording") ||
            norm.matches(Regex("""^(track|audio|song|part|bagian)?\s*\d{1,3}$"""))
    }

    private fun cleanArchiveTitle(raw: String): String {
        return raw.trim()
            .replace('_', ' ')
            .replace(Regex("""^\d{1,3}[\s.)-]+(?=[A-Za-z\u3040-\u9FFF])"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    private fun fetchMetadata(identifier: String): JSONObject? {
        val url = "https://archive.org/metadata/${enc(identifier)}"
        return httpGetString(url)?.let { runCatching { JSONObject(it) }.getOrNull() }
    }

    private fun jsonText(value: Any?): String = when (value) {
        is String -> value.trim()
        is JSONArray -> (0 until value.length()).mapNotNull { index ->
            value.optString(index).takeIf { it.isNotBlank() }
        }.joinToString(", ")
        else -> ""
    }

    private fun httpGetString(
        urlString: String,
        connectMs: Int = 8_000,
        readMs: Int = 12_000
    ): String? = runCatching {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectMs
            readTimeout = readMs
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Kyoutify/1.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun httpPostJsonString(
        urlString: String,
        jsonBody: String,
        headers: Map<String, String> = emptyMap()
    ): String? = runCatching {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 7_000
            instanceFollowRedirects = true
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Kyoutify/1.0")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            connection.outputStream.use { os ->
                os.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun pathSegment(value: String): String =
        enc(value).replace("+", "%20").replace("%2F", "/")
}
