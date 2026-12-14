package com.tgdownloader.app.data

import com.tgdownloader.app.BuildConfig
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class GitHubUpdateResult(
    val updateRequired: Boolean,
    val latestVersion: String,
    val releaseUrl: String,
    val downloadUrl: String?,
    val downloadSize: Long?,
    val downloadSha256: String?,
    val releaseNotes: String?,
    val versionCode: Int? = null,
)

object GitHubReleaseUpdater {
    suspend fun check(): GitHubUpdateResult? = withContext(Dispatchers.IO) {
        val repository = BuildConfig.GITHUB_REPOSITORY.trim().trim('/')
        if (!repository.matches(Regex("""[\w.-]+/[\w.-]+"""))) return@withContext null
        val manifestResult = runCatching {
            checkManifest(repository)
        }.getOrNull()
        if (manifestResult != null) return@withContext manifestResult

        val connection = URL(
            "https://api.github.com/repos/$repository/releases/latest",
        ).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        connection.setRequestProperty("User-Agent", "TG-Local/${BuildConfig.VERSION_NAME}")
        try {
            val body = if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                val errorBody = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                error(errorBody ?: "GitHub 更新检查失败：HTTP ${connection.responseCode}")
            }
            val release = JSONObject(body)
            val latestVersion = release.getString("tag_name").trimStart('v', 'V')
            val assets = release.optJSONArray("assets")
            val apkAssets = mutableListOf<Pair<String, String>>()
            val apkSizes = mutableMapOf<String, Long>()
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.getJSONObject(index)
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        val name = asset.optString("name")
                        val url = asset.optString("browser_download_url")
                        if (
                            name.isNotBlank() &&
                            isTrustedDownloadUrl(url) &&
                            asset.optLong("size").let { it <= 0L || it <= MAX_APK_BYTES }
                        ) {
                            apkAssets += name to url
                            apkSizes[name] = asset.optLong("size").takeIf { it > 0 }
                                ?: 0L
                        }
                    }
                }
            }
            val preferredIndex = preferredAssetIndex(
                assetNames = apkAssets.map { it.first },
                supportedAbis = Build.SUPPORTED_ABIS.toList(),
            )
            val apkUrl = apkAssets.getOrNull(preferredIndex)?.second
            val hasNewerVersion = compareVersions(
                latestVersion,
                BuildConfig.VERSION_NAME,
            ) > 0
            GitHubUpdateResult(
                // Never lock the UI behind a force-update dialog that cannot
                // actually download a valid package.
                updateRequired = hasNewerVersion && apkUrl != null,
                latestVersion = latestVersion,
                releaseUrl = release.getString("html_url"),
                downloadUrl = apkUrl,
                downloadSize = apkAssets.getOrNull(preferredIndex)
                    ?.first
                    ?.let(apkSizes::get)
                    ?.takeIf { it > 0 },
                downloadSha256 = null,
                releaseNotes = release.optString("body").takeIf(String::isNotBlank),
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun checkManifest(repository: String): GitHubUpdateResult {
        val cacheBuster = System.currentTimeMillis() / 300_000L
        val connection = URL(
            "https://raw.githubusercontent.com/$repository/main/latest.json?check=$cacheBuster",
        ).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 15_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "TG-Local/${BuildConfig.VERSION_NAME}")
        return try {
            check(connection.responseCode in 200..299) {
                "GitHub 更新清单不可用：HTTP ${connection.responseCode}"
            }
            val manifest = JSONObject(
                connection.inputStream.bufferedReader().use { it.readText() },
            )
            val latestVersion = manifest.getString("version").trimStart('v', 'V')
            val versionCode = manifest.optInt("version_code", manifest.optInt("versionCode", 0)).takeIf { it > 0 }
            val assets = manifest.optJSONObject("assets_v2")
                ?: manifest.getJSONObject("assets")
            data class ManifestAsset(
                val abi: String,
                val url: String,
                val size: Long?,
                val sha256: String?,
            )
            val apkAssets = mutableListOf<ManifestAsset>()
            assets.keys().forEach { abi ->
                when (val value = assets.opt(abi)) {
                    is JSONObject -> {
                        val url = value.optString("url")
                        if (
                            isTrustedDownloadUrl(url) &&
                            value.optLong("size").let { it <= 0L || it <= MAX_APK_BYTES }
                        ) {
                            apkAssets += ManifestAsset(
                                abi = abi,
                                url = url,
                                size = value.optLong("size").takeIf { it > 0 },
                                sha256 = value.optString("sha256")
                                    .trim()
                                    .takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) },
                            )
                        }
                    }
                    is String -> if (isTrustedDownloadUrl(value)) {
                        apkAssets += ManifestAsset(abi, value, null, null)
                    }
                }
            }
            val preferredIndex = preferredAssetIndex(
                assetNames = apkAssets.map { "${it.abi}.apk" },
                supportedAbis = Build.SUPPORTED_ABIS.toList(),
            )
            val preferredAsset = apkAssets.getOrNull(preferredIndex)
            val hasNewerVersion = versionCode?.let { it > BuildConfig.VERSION_CODE }
                ?: (compareVersions(latestVersion, BuildConfig.VERSION_NAME) > 0)
            GitHubUpdateResult(
                updateRequired = hasNewerVersion && preferredAsset != null,
                latestVersion = latestVersion,
                releaseUrl = manifest.getString("release_url"),
                downloadUrl = preferredAsset?.url,
                downloadSize = preferredAsset?.size,
                downloadSha256 = preferredAsset?.sha256,
                releaseNotes = manifest.optString("notes").takeIf(String::isNotBlank),
                versionCode = versionCode,
            )
        } finally {
            connection.disconnect()
        }
    }

    internal fun compareVersions(left: String, right: String): Int {
        fun parts(value: String): Pair<List<Long>, String?> {
            val normalized = value.trim().trimStart('v', 'V').substringBefore('+')
            val match = Regex("^(\\d+(?:\\.\\d+)*)(?:[-_](.+))?$").matchEntire(normalized)
                ?: return emptyList<Long>() to normalized
            return match.groupValues[1].split('.').map { it.toLongOrNull() ?: Long.MAX_VALUE } to
                match.groupValues[2].takeIf(String::isNotBlank)?.lowercase()
        }
        val (leftParts, leftPre) = parts(left)
        val (rightParts, rightPre) = parts(right)
        val length = maxOf(leftParts.size, rightParts.size)
        for (index in 0 until length) {
            val comparison = (leftParts.getOrNull(index) ?: 0L)
                .compareTo(rightParts.getOrNull(index) ?: 0L)
            if (comparison != 0) return comparison
        }
        if (leftPre == null && rightPre == null) return 0
        if (leftPre == null) return 1
        if (rightPre == null) return -1
        val tokens = Regex("[a-z]+|\\d+")
        val a = tokens.findAll(leftPre).map { it.value }.toList()
        val b = tokens.findAll(rightPre).map { it.value }.toList()
        for (index in 0 until minOf(a.size, b.size)) {
            val x = a[index].toLongOrNull()
            val y = b[index].toLongOrNull()
            val result = when {
                x != null && y != null -> x.compareTo(y)
                x != null -> -1
                y != null -> 1
                else -> a[index].compareTo(b[index])
            }
            if (result != 0) return result
        }
        return a.size.compareTo(b.size)
    }

    internal fun preferredAssetIndex(
        assetNames: List<String>,
        supportedAbis: List<String>,
    ): Int {
        if (assetNames.isEmpty()) return -1
        val normalizedNames = assetNames.map(String::lowercase)
        supportedAbis.forEach { abi ->
            val normalizedAbi = abi.lowercase()
            val index = normalizedNames.indexOfFirst { name ->
                when (normalizedAbi) {
                    // `x86_64` contains `x86`; a substring match can install an
                    // incompatible 64-bit package on a 32-bit-only emulator/device.
                    "x86" -> name.contains("x86") && !name.contains("x86_64")
                    else -> name.contains(normalizedAbi)
                }
            }
            if (index >= 0) return index
        }
        val universalIndex = normalizedNames.indexOfFirst { name ->
            name.contains("universal") || name.contains("-all.")
        }
        return universalIndex.takeIf { it >= 0 } ?: 0
    }

    /** Only official GitHub HTTPS endpoints may supply executable updates. */
    internal fun isTrustedDownloadUrl(value: String): Boolean {
        val uri = runCatching { URI(value.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.userInfo != null || (uri.port != -1 && uri.port != 443)) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        return host == "github.com" ||
            host == "www.github.com" ||
            host == "objects.githubusercontent.com" ||
            host == "release-assets.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    internal fun isAcceptableApkSize(bytes: Long): Boolean =
        bytes in 1..MAX_APK_BYTES

    internal const val MAX_APK_BYTES = 256L * 1024L * 1024L
}
