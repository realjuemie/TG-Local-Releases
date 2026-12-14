package com.tgdownloader.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseUpdaterTest {
    @Test fun stableReleasesUpgradePreviewBuilds() {
        assertTrue(GitHubReleaseUpdater.compareVersions("2.1.7", "2.1.7-test1") > 0)
        assertTrue(GitHubReleaseUpdater.compareVersions("2.2.0-test10", "2.2.0-test2") > 0)
        assertTrue(GitHubReleaseUpdater.compareVersions("2.2.0-test1", "2.1.7") > 0)
        assertTrue(GitHubReleaseUpdater.compareVersions("2.2.0-rc1", "2.2.0") < 0)
        assertEquals(0, GitHubReleaseUpdater.compareVersions("v2.2.0+build1", "2.2.0+build2"))
    }
    @Test
    fun newerSemanticVersionIsRequired() {
        assertTrue(GitHubReleaseUpdater.compareVersions("0.4.1", "0.4.0") > 0)
        assertTrue(GitHubReleaseUpdater.compareVersions("1.0.0", "0.99.99") > 0)
    }

    @Test
    fun versionPrefixAndDifferentSegmentLengthsAreHandled() {
        assertEquals(0, GitHubReleaseUpdater.compareVersions("v0.4.0", "0.4"))
    }

    @Test
    fun matchingAbiIsPreferredOverUniversal() {
        val assets = listOf(
            "TG-Local-v0.4.2-universal.apk",
            "TG-Local-v0.4.2-armeabi-v7a.apk",
            "TG-Local-v0.4.2-arm64-v8a.apk",
        )
        assertEquals(
            2,
            GitHubReleaseUpdater.preferredAssetIndex(
                assetNames = assets,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            ),
        )
    }

    @Test
    fun universalIsUsedWhenNoAbiMatches() {
        val assets = listOf(
            "TG-Local-v0.4.2-x86.apk",
            "TG-Local-v0.4.2-universal.apk",
        )
        assertEquals(
            1,
            GitHubReleaseUpdater.preferredAssetIndex(
                assetNames = assets,
                supportedAbis = listOf("riscv64"),
            ),
        )
    }

    @Test
    fun x86DoesNotSelectX8664Asset() {
        val assets = listOf(
            "TG-Local-v2.1.6-x86_64.apk",
            "TG-Local-v2.1.6-x86.apk",
            "TG-Local-v2.1.6-universal.apk",
        )
        assertEquals(
            1,
            GitHubReleaseUpdater.preferredAssetIndex(
                assetNames = assets,
                supportedAbis = listOf("x86"),
            ),
        )
    }

    @Test
    fun executableUpdateUrlMustUseTrustedGithubHttpsHost() {
        assertTrue(
            GitHubReleaseUpdater.isTrustedDownloadUrl(
                "https://github.com/example/project/releases/download/v1/app.apk",
            ),
        )
        assertTrue(
            GitHubReleaseUpdater.isTrustedDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/app.apk",
            ),
        )
        assertFalse(
            GitHubReleaseUpdater.isTrustedDownloadUrl(
                "http://github.com/example/project/releases/download/v1/app.apk",
            ),
        )
        assertFalse(
            GitHubReleaseUpdater.isTrustedDownloadUrl(
                "https://github.com.evil.example/app.apk",
            ),
        )
        assertFalse(
            GitHubReleaseUpdater.isTrustedDownloadUrl(
                "https://user@github.com/example/project/app.apk",
            ),
        )
    }

    @Test
    fun apkSizeIsBounded() {
        assertTrue(GitHubReleaseUpdater.isAcceptableApkSize(1L))
        assertTrue(
            GitHubReleaseUpdater.isAcceptableApkSize(
                GitHubReleaseUpdater.MAX_APK_BYTES,
            ),
        )
        assertFalse(GitHubReleaseUpdater.isAcceptableApkSize(0L))
        assertFalse(
            GitHubReleaseUpdater.isAcceptableApkSize(
                GitHubReleaseUpdater.MAX_APK_BYTES + 1L,
            ),
        )
    }
}
