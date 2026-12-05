package com.example.data.repository

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val tagName: String,
    val title: String,
    val changelog: String,
    val releaseUrl: String,
    val apkDownloadUrl: String? = null,
    val isMandatory: Boolean = false
) {
    val preferredOpenUrl: String
        get() = apkDownloadUrl?.takeIf { it.startsWith("http") } ?: releaseUrl
}

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
    data object NotConfigured : UpdateCheckResult
}

internal sealed interface UpdateSourceEndpoint {
    data class GitHubRelease(val ownerRepo: String, val apiUrl: String) : UpdateSourceEndpoint
    data class JsonManifest(val url: String) : UpdateSourceEndpoint
}

/**
 * Pemeriksa pembaruan aplikasi Kyoutify melalui GitHub Releases API (selaras dengan tag `build-<N>`
 * pada workflow CI) atau manifest JSON kustom, lalu membuka tautan unduhan melalui browser sistem.
 */
object AppUpdateChecker {

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String,
        configuredRepo: String,
        configuredManifestUrl: String,
        customSourceOverride: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val rawSource = customSourceOverride.trim()
            .ifBlank { configuredManifestUrl.trim() }
            .ifBlank { configuredRepo.trim() }

        val endpoint = resolveEndpoint(rawSource) ?: return@withContext UpdateCheckResult.NotConfigured

        val rawBody = when (endpoint) {
            is UpdateSourceEndpoint.GitHubRelease -> httpGetJson(
                urlString = endpoint.apiUrl,
                accept = "application/vnd.github+json"
            )
            is UpdateSourceEndpoint.JsonManifest -> httpGetJson(
                urlString = endpoint.url,
                accept = "application/json"
            )
        } ?: return@withContext UpdateCheckResult.Error(
            "Tidak dapat terhubung ke server pembaruan."
        )

        val parsed = when (endpoint) {
            is UpdateSourceEndpoint.GitHubRelease -> parseGitHubReleaseJson(rawBody)
            is UpdateSourceEndpoint.JsonManifest -> parseManifestJson(rawBody)
        } ?: return@withContext UpdateCheckResult.UpToDate(currentVersionName, currentVersionCode)

        if (isUpdateAvailable(parsed, currentVersionCode, currentVersionName)) {
            UpdateCheckResult.Available(parsed)
        } else {
            UpdateCheckResult.UpToDate(currentVersionName, currentVersionCode)
        }
    }

    internal fun resolveEndpoint(rawSource: String): UpdateSourceEndpoint? {
        val source = rawSource.trim().trimEnd('/')
        if (source.isBlank()) return null

        // Format "owner/repo"
        val ownerRepoRegex = Regex("""^([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)$""")
        if (ownerRepoRegex.matches(source)) {
            return UpdateSourceEndpoint.GitHubRelease(
                ownerRepo = source,
                apiUrl = "https://api.github.com/repos/$source/releases/latest"
            )
        }

        // URL GitHub repository: https://github.com/owner/repo
        val ghWebMatch = Regex("""^https?://(?:www\.)?github\.com/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+?)(?:\.git|/releases.*)?$""", RegexOption.IGNORE_CASE)
            .matchEntire(source)
        if (ghWebMatch != null) {
            val repo = ghWebMatch.groupValues[1]
            return UpdateSourceEndpoint.GitHubRelease(
                ownerRepo = repo,
                apiUrl = "https://api.github.com/repos/$repo/releases/latest"
            )
        }

        // URL GitHub API langsung
        val ghApiMatch = Regex("""^https?://api\.github\.com/repos/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)(?:/releases(?:/latest)?)?$""", RegexOption.IGNORE_CASE)
            .matchEntire(source)
        if (ghApiMatch != null) {
            val repo = ghApiMatch.groupValues[1]
            return UpdateSourceEndpoint.GitHubRelease(
                ownerRepo = repo,
                apiUrl = "https://api.github.com/repos/$repo/releases/latest"
            )
        }

        if (source.startsWith("http://") || source.startsWith("https://")) {
            return UpdateSourceEndpoint.JsonManifest(source)
        }

        return null
    }

    internal fun parseGitHubReleaseJson(rawJson: String?): AppUpdateInfo? {
        if (rawJson.isNullOrBlank()) return null
        val obj = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        if (obj.boolOrNull("draft") == true) return null

        val tagName = obj.stringOrNull("tag_name")?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val htmlUrl = obj.stringOrNull("html_url")?.trim()?.takeIf { it.startsWith("http") } ?: return null
        val title = obj.stringOrNull("name")?.trim()?.takeIf { it.isNotBlank() } ?: "Kyoutify $tagName"
        val body = obj.stringOrNull("body")?.trim().orEmpty()

        val buildNum = parseBuildNumberFromTag(tagName)
        val versionCode = if (buildNum != null) buildNum + 10 else 0
        val versionName = when {
            buildNum != null -> "1.1.$buildNum"
            else -> tagName.removePrefix("v").removePrefix("V").trim()
        }

        val assets = obj["assets"] as? JsonArray
        val apkDownloadUrl = assets?.mapNotNull { el ->
            val asset = el as? JsonObject ?: return@mapNotNull null
            val name = asset.stringOrNull("name").orEmpty().lowercase()
            val url = asset.stringOrNull("browser_download_url")?.takeIf { it.startsWith("http") }
                ?: return@mapNotNull null
            if (name.endsWith(".apk")) url else null
        }?.firstOrNull()

        return AppUpdateInfo(
            versionCode = versionCode,
            versionName = versionName,
            tagName = tagName,
            title = title,
            changelog = body.ifBlank { "Pembaruan aplikasi Kyoutify terbaru siap diunduh." },
            releaseUrl = htmlUrl,
            apkDownloadUrl = apkDownloadUrl,
            isMandatory = false
        )
    }

    internal fun parseManifestJson(rawJson: String?): AppUpdateInfo? {
        if (rawJson.isNullOrBlank()) return null
        val obj = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null

        val versionCode = obj.intOrNull("versionCode")
            ?: obj.intOrNull("version_code")
            ?: 0
        val versionName = (obj.stringOrNull("versionName")
            ?: obj.stringOrNull("version_name")
            ?: obj.stringOrNull("version"))?.trim().orEmpty()
        if (versionCode <= 0 && versionName.isBlank()) return null

        val tagName = (obj.stringOrNull("tagName") ?: obj.stringOrNull("tag_name"))?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: versionName.ifBlank { "build-$versionCode" }
        val downloadUrl = (obj.stringOrNull("downloadUrl")
            ?: obj.stringOrNull("download_url")
            ?: obj.stringOrNull("apkUrl")
            ?: obj.stringOrNull("apk_url"))?.trim()?.takeIf { it.startsWith("http") }
        val releaseUrl = (obj.stringOrNull("releaseUrl")
            ?: obj.stringOrNull("release_url")
            ?: obj.stringOrNull("url")
            ?: downloadUrl)?.trim()?.takeIf { it.startsWith("http") }
            ?: return null
        val title = obj.stringOrNull("title")?.trim()?.takeIf { it.isNotBlank() }
            ?: "Pembaruan Kyoutify ${versionName.ifBlank { "#$versionCode" }}"
        val changelog = (obj.stringOrNull("changelog")
            ?: obj.stringOrNull("notes")
            ?: obj.stringOrNull("body"))?.trim().orEmpty()
            .ifBlank { "Pembaruan Kyoutify tersedia." }
        val mandatory = obj.boolOrNull("mandatory") == true || obj.boolOrNull("isMandatory") == true

        return AppUpdateInfo(
            versionCode = versionCode,
            versionName = versionName.ifBlank { "1.1.$versionCode" },
            tagName = tagName,
            title = title,
            changelog = changelog,
            releaseUrl = releaseUrl,
            apkDownloadUrl = downloadUrl,
            isMandatory = mandatory
        )
    }

    internal fun parseBuildNumberFromTag(tag: String): Int? {
        val match = Regex("""^(?:build[-_]?|r)(\d+)$""", RegexOption.IGNORE_CASE).matchEntire(tag.trim())
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    internal fun isUpdateAvailable(
        remote: AppUpdateInfo,
        currentVersionCode: Int,
        currentVersionName: String
    ): Boolean {
        if (remote.versionCode > 0 && currentVersionCode > 0 && remote.versionCode > currentVersionCode) {
            return true
        }
        return compareSemver(remote.versionName, currentVersionName) > 0
    }

    internal fun compareSemver(remoteVersion: String, currentVersion: String): Int {
        val remoteParts = extractNumericSegments(remoteVersion)
        val currentParts = extractNumericSegments(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return 0
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun extractNumericSegments(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return Regex("""\d+""").findAll(cleaned).mapNotNull { it.value.toIntOrNull() }.toList()
    }

    private fun httpGetJson(urlString: String, accept: String): String? = runCatching {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4_500
            readTimeout = 6_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "Kyoutify-Android/1.0")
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

    private fun JsonObject.stringOrNull(key: String): String? {
        val prim = this[key] as? JsonPrimitive ?: return null
        return if (prim is JsonNull) null else prim.content
    }

    private fun JsonObject.boolOrNull(key: String): Boolean? {
        val prim = this[key] as? JsonPrimitive ?: return null
        return prim.content.toBooleanStrictOrNull()
    }

    private fun JsonObject.intOrNull(key: String): Int? {
        val prim = this[key] as? JsonPrimitive ?: return null
        return prim.content.toIntOrNull()
    }
}
