package com.example

import com.example.data.repository.OnlineMusicRepository
import com.example.data.repository.RemoteMetadataFetcher
import com.example.model.OnlineTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteMetadataAndOnlineTest {

    @Test
    fun normalizesMessyFilenameWithTrackNumberUnderscoresAndTags() {
        val q = RemoteMetadataFetcher.normalizeTrackMetadata(
            rawTitle = "01. YOASOBI - アイドル (Official Music Video) feat. Someone.mp3",
            rawArtist = "Internet Archive",
            rawAlbum = "Lagu Online"
        )
        assertEquals("YOASOBI", q.artist)
        assertEquals("アイドル", q.title)
        assertEquals("", q.album)
    }

    @Test
    fun normalizesUnderscoreFilenameAndExtractsAlternateBracketTitle() {
        val q = RemoteMetadataFetcher.normalizeTrackMetadata(
            rawTitle = "03_Kenshi_Yonezu_-_Lemon_[Lyrics_HD].flac",
            rawArtist = "<unknown>",
            rawAlbum = "Album Tidak Diketahui"
        )
        assertEquals("Kenshi Yonezu", q.artist)
        assertEquals("Lemon", q.title)

        val bilingual = RemoteMetadataFetcher.normalizeTrackMetadata(
            rawTitle = "夜に駆ける (Yoru ni Kakeru)",
            rawArtist = "YOASOBI"
        )
        assertEquals("Yoru ni Kakeru", bilingual.alternateTitle)
    }

    @Test
    fun parsesFullLengthAudiusTracksWithout30sLimit() {
        val sampleJson = """
            {
              "data": [
                {
                  "id": "D7Ky5",
                  "title": "Midnight City Horizon",
                  "duration": 234,
                  "is_streamable": true,
                  "user": { "name": "Kyouto Wave" },
                  "artwork": {
                    "150x150": "https://node.example/150.jpg",
                    "480x480": "https://node.example/480.jpg"
                  }
                },
                {
                  "id": "Short1",
                  "title": "Midnight Snippet",
                  "duration": 10,
                  "is_streamable": true,
                  "user": { "name": "Other" }
                }
              ]
            }
        """.trimIndent()

        val parsed = OnlineMusicRepository.parseAudiusTrackArray(sampleJson, "Midnight City Horizon")
        assertEquals(1, parsed.size)
        val fullTrack = parsed.first()
        assertEquals("audius:D7Ky5", fullTrack.identifier)
        assertEquals(234_000L, fullTrack.durationMs)
        assertEquals("https://node.example/480.jpg", fullTrack.artworkUrl)
        assertTrue(fullTrack.streamUrl!!.contains("/v1/tracks/D7Ky5/stream"))
    }

    @Test
    fun onlineRelevanceScoringRejectsUnrelatedResultsAndPrioritizesExactTitle() {
        val exact = OnlineTrack(
            identifier = "audius:1",
            title = "Idol",
            artist = "YOASOBI",
            durationMs = 213_000L,
            streamUrl = "https://api.audius.co/v1/tracks/1/stream?app_name=Kyoutify"
        )
        val unrelated = OnlineTrack(
            identifier = "ia:random",
            title = "City Weather Report 1998",
            artist = "Public Radio"
        )

        val exactScore = OnlineMusicRepository.scoreOnlineMatch("YOASOBI Idol", exact)
        val badScore = OnlineMusicRepository.scoreOnlineMatch("YOASOBI Idol", unrelated)
        assertTrue("Exact track should match strongly: $exactScore", exactScore > 0)
        assertTrue("Unrelated track should be rejected: $badScore", badScore < 0)
    }

    @Test
    fun picksLrcLibCandidateEvenWithVariantSuffixesAndFloatDuration() {
        val rawJson = """
            [
              {
                "trackName": "Idol",
                "artistName": "YOASOBI",
                "duration": 213.4,
                "syncedLyrics": "[00:01.00]無敵の笑顔で荒らすメディア",
                "plainLyrics": "無敵の笑顔で荒らすメディア"
              }
            ]
        """.trimIndent()
        val picked = RemoteMetadataFetcher.pickBestLrcLibCandidateFromJson(
            rawJsonArray = rawJson,
            expectedTitle = "Idol (TV Size Nightcore)",
            expectedArtist = "YOASOBI",
            durationSec = 213
        )
        assertNotNull(picked)
        assertTrue(picked!!.second)
        assertTrue(picked.first.contains("無敵の笑顔"))
    }

    @Test
    fun extractsEmbeddedArtistTitleEvenWithOnlineUploaderAndMatchesCrossScriptKanjiRomaji() {
        val q = RemoteMetadataFetcher.normalizeTrackMetadata(
            rawTitle = "YOASOBI - Yoru ni Kakeru (Slowed + Reverb)",
            rawArtist = "NightcoreUploader99",
            rawAlbum = "Lagu Online"
        )
        assertTrue(
            "Expected embedded pair (YOASOBI, Yoru ni Kakeru), got ${q.embeddedArtistTitlePairs}",
            q.embeddedArtistTitlePairs.any { (a, t) ->
                a.equals("YOASOBI", ignoreCase = true) && t.equals("Yoru ni Kakeru", ignoreCase = true)
            }
        )

        val lrclibJson = """
            [
              {
                "trackName": "夜に駆ける",
                "artistName": "YOASOBI",
                "duration": 259.0,
                "syncedLyrics": "[00:05.00]沈むように溶けてゆくように",
                "plainLyrics": "沈むように溶けてゆくように"
              }
            ]
        """.trimIndent()
        val picked = RemoteMetadataFetcher.pickBestLrcLibCandidateFromJson(
            rawJsonArray = lrclibJson,
            expectedTitle = "Yoru ni Kakeru",
            expectedArtist = "NightcoreUploader99",
            durationSec = 0,
            alternateTitles = q.embeddedArtistTitlePairs.map { it.second },
            alternateArtists = q.embeddedArtistTitlePairs.map { it.first }
        )
        assertNotNull("Expected Romaji query to match Japanese Kanji LRCLIB track", picked)
        assertTrue(picked!!.second)
        assertTrue(picked.first.contains("沈むように"))
    }

    @Test
    fun parsesYoutubeMusicSearchAndExtractsPublisherFromLabelUpload() {
        val rawYtm = """
            {
              "contents": {
                "tabbedSearchResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [{
                            "musicShelfRenderer": {
                              "contents": [
                                {
                                  "musicResponsiveListItemRenderer": {
                                    "playlistItemData": { "videoId": "abc123XYZ01" },
                                    "flexColumns": [
                                      {
                                        "musicResponsiveListItemFlexColumnRenderer": {
                                          "text": { "runs": [{ "text": "Bernadya - Sesi Potret Live" }] }
                                        }
                                      },
                                      {
                                        "musicResponsiveListItemFlexColumnRenderer": {
                                          "text": { "runs": [{ "text": "Video" }, { "text": " • " }, { "text": "Juni Records" }, { "text": " • " }, { "text": "4:12" }] }
                                        }
                                      }
                                    ]
                                  }
                                },
                                {
                                  "musicResponsiveListItemRenderer": {
                                    "playlistItemData": { "videoId": "short000001" },
                                    "flexColumns": [
                                      {
                                        "musicResponsiveListItemFlexColumnRenderer": {
                                          "text": { "runs": [{ "text": "Cuplikan 25 Detik" }] }
                                        }
                                      },
                                      {
                                        "musicResponsiveListItemFlexColumnRenderer": {
                                          "text": { "runs": [{ "text": "Uploader" }, { "text": " • " }, { "text": "0:25" }] }
                                        }
                                      }
                                    ]
                                  }
                                }
                              ]
                            }
                          }]
                        }
                      }
                    }
                  }]
                }
              }
            }
        """.trimIndent()

        val parsed = OnlineMusicRepository.parseYoutubeMusicSearchJson(rawYtm)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("yt:abc123XYZ01", item.identifier)
        assertEquals("Bernadya", item.artist)
        assertEquals("Juni Records", item.publisher)
        assertEquals(252_000L, item.durationMs)
    }

    @Test
    fun parsesPipedSearchAndStreamSelectionPreferringFullAudio() {
        val pipedSearch = """
            {
              "items": [
                { "type": "channel", "url": "/channel/UC123", "name": "Musica Studios" },
                {
                  "type": "stream",
                  "url": "/watch?v=vid98765432",
                  "title": "NOAH - Separuh Aku",
                  "uploaderName": "Musica Studios",
                  "duration": 270,
                  "thumbnail": "https://img.example/thumb.jpg"
                }
              ]
            }
        """.trimIndent()
        val parsed = OnlineMusicRepository.parsePipedSearchJson(pipedSearch)
        assertEquals(1, parsed.size)
        assertEquals("yt:vid98765432", parsed.first().identifier)
        assertEquals("NOAH", parsed.first().artist)
        assertEquals("Musica Studios", parsed.first().publisher)

        val streamJson = """
            {
              "duration": 270,
              "audioStreams": [
                { "url": "https://cdn.example/opus.webm", "mimeType": "audio/webm", "bitrate": 160000 },
                { "url": "https://cdn.example/aac.m4a", "mimeType": "audio/mp4", "bitrate": 130000 }
              ]
            }
        """.trimIndent()
        val resolved = OnlineMusicRepository.parsePipedStreamResponse(streamJson, parsed.first())
        assertNotNull(resolved)
        assertEquals("https://cdn.example/aac.m4a", resolved!!.streamUrl)
        assertEquals(270_000L, resolved.durationMs)

        val invidiousJson = """
            {
              "lengthSeconds": 270,
              "adaptiveFormats": [
                { "itag": "140", "type": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": "128000", "url": "https://raw.example/audio" }
              ]
            }
        """.trimIndent()
        val resolvedInv = OnlineMusicRepository.parseInvidiousStreamResponse(
            rawJson = invidiousJson,
            instanceBase = "https://inv.example",
            videoId = "vid98765432",
            track = parsed.first()
        )
        assertNotNull(resolvedInv)
        assertTrue(resolvedInv!!.streamUrl!!.contains("https://inv.example/latest_version?id=vid98765432&itag=140&local=true"))
    }

    @Test
    fun parsesPublisherAndCreatorSearchIntentAndScoresPublisherMatches() {
        val intent = OnlineMusicRepository.parseSearchIntent("penerbit: Musica Studios")
        assertEquals("Musica Studios", intent.cleanQuery)
        assertTrue(intent.preferPublisherOrCreator)

        val track = OnlineTrack(
            identifier = "yt:music123",
            title = "Separuh Aku",
            artist = "NOAH",
            publisher = "Musica Studios",
            durationMs = 268_000L
        )
        val score = OnlineMusicRepository.scoreOnlineMatch(
            query = intent.cleanQuery,
            item = track,
            preferPublisherOrCreator = intent.preferPublisherOrCreator
        )
        assertTrue("Expected publisher match score > 0, got $score", score > 100)
    }

    @Test
    fun parsesYoutubeiPlayerResponsePreferringAudioAdaptiveAndFallingBackToProgressive() {
        val baseTrack = OnlineTrack(
            identifier = "yt:test1234567",
            title = "Sesi Potret",
            artist = "Artis"
        )
        val adaptiveJson = """
            {
              "playabilityStatus": { "status": "OK" },
              "videoDetails": { "lengthSeconds": "245" },
              "streamingData": {
                "adaptiveFormats": [
                  { "itag": 251, "mimeType": "audio/webm; codecs=\"opus\"", "bitrate": 140000, "url": "https://cdn.example/audio.webm" },
                  { "itag": 140, "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": 128000, "url": "https://cdn.example/audio.m4a" }
                ],
                "formats": [
                  { "itag": 18, "mimeType": "video/mp4", "bitrate": 380000, "url": "https://cdn.example/prog.mp4" }
                ]
              }
            }
        """.trimIndent()
        val parsedAdaptive = OnlineMusicRepository.parseYoutubeiPlayerResponse(adaptiveJson, baseTrack)
        assertNotNull(parsedAdaptive)
        assertEquals("https://cdn.example/audio.m4a", parsedAdaptive!!.streamUrl)
        assertEquals(245_000L, parsedAdaptive.durationMs)

        val progressiveOnlyJson = """
            {
              "playabilityStatus": { "status": "OK" },
              "videoDetails": { "lengthSeconds": "190" },
              "streamingData": {
                "adaptiveFormats": [
                  { "itag": 140, "mimeType": "audio/mp4", "bitrate": 128000, "signatureCipher": "s=abc" }
                ],
                "formats": [
                  { "itag": 18, "mimeType": "video/mp4", "bitrate": 360000, "url": "https://cdn.example/prog18.mp4" }
                ]
              }
            }
        """.trimIndent()
        val parsedProgressive = OnlineMusicRepository.parseYoutubeiPlayerResponse(progressiveOnlyJson, baseTrack)
        assertNotNull(parsedProgressive)
        assertEquals("https://cdn.example/prog18.mp4", parsedProgressive!!.streamUrl)
        assertEquals(190_000L, parsedProgressive.durationMs)
    }
}
