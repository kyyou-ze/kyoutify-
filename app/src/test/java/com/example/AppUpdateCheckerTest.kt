package com.example

import com.example.data.repository.AppUpdateChecker
import com.example.data.repository.UpdateSourceEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun parsesGitHubCiReleaseAndDetectsNewerBuild() {
        val releaseJson = """
            {
              "tag_name": "build-45",
              "name": "Kyoutify build #45",
              "draft": false,
              "html_url": "https://github.com/user/kyoutify/releases/tag/build-45",
              "body": "- Perbaikan pemutar online\n- Dukungan notifikasi update",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "browser_download_url": "https://github.com/user/kyoutify/releases/download/build-45/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val info = AppUpdateChecker.parseGitHubReleaseJson(releaseJson)
        assertNotNull(info)
        assertEquals(55, info!!.versionCode)
        assertEquals("1.1.45", info.versionName)
        assertEquals(
            "https://github.com/user/kyoutify/releases/download/build-45/app-debug.apk",
            info.preferredOpenUrl
        )

        assertTrue(
            AppUpdateChecker.isUpdateAvailable(
                remote = info,
                currentVersionCode = 2,
                currentVersionName = "1.1"
            )
        )
        assertFalse(
            AppUpdateChecker.isUpdateAvailable(
                remote = info,
                currentVersionCode = 55,
                currentVersionName = "1.1.45"
            )
        )
    }

    @Test
    fun parsesCustomManifestJsonAndComparesSemver() {
        val manifestJson = """
            {
              "versionCode": 12,
              "versionName": "1.2.0",
              "title": "Rilis Stabil v1.2.0",
              "changelog": "Streaming lebih cepat dan pencarian penerbit.",
              "downloadUrl": "https://kyoutify.example/kyoutify-1.2.0.apk",
              "releaseUrl": "https://kyoutify.example/releases"
            }
        """.trimIndent()

        val info = AppUpdateChecker.parseManifestJson(manifestJson)
        assertNotNull(info)
        assertEquals(12, info!!.versionCode)
        assertEquals("1.2.0", info.versionName)
        assertTrue(
            AppUpdateChecker.isUpdateAvailable(
                remote = info,
                currentVersionCode = 12,
                currentVersionName = "1.1.9"
            )
        )
        assertFalse(
            AppUpdateChecker.isUpdateAvailable(
                remote = info,
                currentVersionCode = 15,
                currentVersionName = "1.2.0"
            )
        )
    }

    @Test
    fun resolvesGitHubOwnerRepoAndCustomManifestEndpoints() {
        val gh = AppUpdateChecker.resolveEndpoint("zainil/kyoutify")
        assertTrue(gh is UpdateSourceEndpoint.GitHubRelease)
        assertEquals(
            "https://api.github.com/repos/zainil/kyoutify/releases/latest",
            (gh as UpdateSourceEndpoint.GitHubRelease).apiUrl
        )

        val ghUrl = AppUpdateChecker.resolveEndpoint("https://github.com/zainil/kyoutify/releases")
        assertTrue(ghUrl is UpdateSourceEndpoint.GitHubRelease)
        assertEquals("zainil/kyoutify", (ghUrl as UpdateSourceEndpoint.GitHubRelease).ownerRepo)

        val manifest = AppUpdateChecker.resolveEndpoint("https://kyoutify.example/update.json")
        assertTrue(manifest is UpdateSourceEndpoint.JsonManifest)
    }
}
