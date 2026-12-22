package com.aila.quicktrack.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val channel: UpdateChannel
) : Comparable<SemanticVersion> {
    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        return channel.rank.compareTo(other.channel.rank)
    }
}

data class GitHubReleaseUpdate(
    val tagName: String,
    val version: SemanticVersion,
    val assetName: String,
    val downloadUrl: String,
    val sizeBytes: Long
) {
    val displayVersionApkName: String
        get() {
            val trimmed = assetName.trim()
            return when {
                trimmed.startsWith("QuickTrack-", ignoreCase = true) ->
                    trimmed.substring("QuickTrack-".length)
                trimmed.isNotEmpty() -> trimmed
                else -> ReleaseVersionParser.formatApkFileName(tagName)
                    .removePrefix("QuickTrack-")
            }
        }
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class Available(val release: GitHubReleaseUpdate) : AppUpdateState
    data class Downloading(val release: GitHubReleaseUpdate, val progressPercent: Int) : AppUpdateState
    data class Downloaded(val release: GitHubReleaseUpdate, val apkFilePath: String) : AppUpdateState
}

object ReleaseVersionParser {
    private val VERSION_REGEX = Regex(
        """v?(\d+)\.(\d+)\.(\d+)(?:[-._]?(alpha|beta|stable))?""",
        RegexOption.IGNORE_CASE
    )
    private val ATOM_TAG_LINK_REGEX = Regex(
        """/releases/tag/([^"'<\s]+)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(raw: String, isPrereleaseHint: Boolean = false): SemanticVersion? {
        val match = VERSION_REGEX.find(raw.trim()) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: return null
        val suffix = match.groupValues[4].lowercase()
        val channel = when (suffix) {
            "alpha" -> UpdateChannel.ALPHA
            "beta" -> UpdateChannel.BETA
            "stable" -> UpdateChannel.STABLE
            else -> if (isPrereleaseHint) UpdateChannel.BETA else UpdateChannel.STABLE
        }
        return SemanticVersion(major, minor, patch, channel)
    }

    fun matchesChannel(releaseChannel: UpdateChannel, selectedChannel: UpdateChannel): Boolean =
        releaseChannel.rank >= selectedChannel.rank

    fun formatApkFileName(tagName: String): String {
        val clean = tagName.trim().removePrefix("v").removePrefix("V")
        return when {
            clean.endsWith("-alpha", ignoreCase = true) ||
                clean.endsWith("-beta", ignoreCase = true) ||
                clean.endsWith("-stable", ignoreCase = true) -> "QuickTrack-$clean.apk"
            else -> "QuickTrack-$clean-stable.apk"
        }
    }

    fun pickBestUpdate(
        releasesJson: String,
        currentVersionName: String,
        selectedChannel: UpdateChannel
    ): GitHubReleaseUpdate? {
        val currentVersion = parse(currentVersionName) ?: return null
        val releases = JSONArray(releasesJson)
        var best: GitHubReleaseUpdate? = null

        for (i in 0 until releases.length()) {
            val obj = releases.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue

            val tagName = obj.optString("tag_name").trim()
            if (tagName.isEmpty()) continue
            val isPrerelease = obj.optBoolean("prerelease", false)

            val parsedVersion = parse(tagName, isPrereleaseHint = isPrerelease) ?: continue
            if (!matchesChannel(parsedVersion.channel, selectedChannel)) continue
            if (parsedVersion <= currentVersion) continue

            val assets = obj.optJSONArray("assets") ?: continue
            var chosenName = ""
            var chosenUrl = ""
            var chosenSize = -1L

            for (j in 0 until assets.length()) {
                val asset = assets.optJSONObject(j) ?: continue
                val name = asset.optString("name").trim()
                val url = asset.optString("browser_download_url").trim()
                if (!name.endsWith(".apk", ignoreCase = true) || url.isEmpty()) continue

                val isPreferredNamed = name.startsWith("QuickTrack-", ignoreCase = true)
                if (chosenUrl.isEmpty() || isPreferredNamed) {
                    chosenName = name
                    chosenUrl = url
                    chosenSize = asset.optLong("size", -1L)
                    if (isPreferredNamed) break
                }
            }

            if (chosenUrl.isEmpty()) continue

            val candidate = GitHubReleaseUpdate(
                tagName = tagName,
                version = parsedVersion,
                assetName = chosenName,
                downloadUrl = chosenUrl,
                sizeBytes = chosenSize
            )
            if (best == null || candidate.version > best.version) {
                best = candidate
            }
        }

        return best
    }

    /**
     * Parses GitHub's public `releases.atom` XML feed as a rate-limit-free fallback
     * when `api.github.com` returns HTTP 403 on shared carrier/VPN IP addresses.
     */
    fun pickBestUpdateFromAtom(
        atomXml: String,
        repoOwner: String,
        repoName: String,
        currentVersionName: String,
        selectedChannel: UpdateChannel
    ): GitHubReleaseUpdate? {
        val currentVersion = parse(currentVersionName) ?: return null
        val seenTags = LinkedHashSet<String>()
        ATOM_TAG_LINK_REGEX.findAll(atomXml).forEach { match ->
            val tag = match.groupValues[1].trim()
            if (tag.isNotEmpty()) {
                seenTags.add(tag)
            }
        }

        var best: GitHubReleaseUpdate? = null
        seenTags.forEach { tagName ->
            val parsedVersion = parse(tagName) ?: return@forEach
            if (!matchesChannel(parsedVersion.channel, selectedChannel)) return@forEach
            if (parsedVersion <= currentVersion) return@forEach

            val assetName = formatApkFileName(tagName)
            val downloadUrl =
                "https://github.com/$repoOwner/$repoName/releases/download/$tagName/$assetName"
            val candidate = GitHubReleaseUpdate(
                tagName = tagName,
                version = parsedVersion,
                assetName = assetName,
                downloadUrl = downloadUrl,
                sizeBytes = -1L
            )
            if (best == null || candidate.version > best.version) {
                best = candidate
            }
        }

        return best
    }
}

object GitHubUpdater {
    private const val REPO_OWNER = "AilaSama"
    private const val REPO_NAME = "Quick-Track"
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=20"
    private const val RELEASES_ATOM_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases.atom"
    private const val USER_AGENT = "QuickTrack-Android"

    fun checkForUpdate(
        currentVersionName: String,
        selectedChannel: UpdateChannel
    ): Result<GitHubReleaseUpdate?> {
        val apiResult = checkViaApi(currentVersionName, selectedChannel)
        if (apiResult.isSuccess) return apiResult

        // Fallback to github.com/releases.atom when api.github.com hits HTTP 403 rate limit
        val atomResult = checkViaAtomFeed(currentVersionName, selectedChannel)
        return if (atomResult.isSuccess) atomResult else apiResult
    }

    private fun checkViaApi(
        currentVersionName: String,
        selectedChannel: UpdateChannel
    ): Result<GitHubReleaseUpdate?> = runCatching {
        val connection = (URL(RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            ReleaseVersionParser.pickBestUpdate(
                releasesJson = body,
                currentVersionName = currentVersionName,
                selectedChannel = selectedChannel
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun checkViaAtomFeed(
        currentVersionName: String,
        selectedChannel: UpdateChannel
    ): Result<GitHubReleaseUpdate?> = runCatching {
        val connection = (URL(RELEASES_ATOM_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/atom+xml, application/xml, text/xml")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val xml = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val candidate = ReleaseVersionParser.pickBestUpdateFromAtom(
                atomXml = xml,
                repoOwner = REPO_OWNER,
                repoName = REPO_NAME,
                currentVersionName = currentVersionName,
                selectedChannel = selectedChannel
            ) ?: return@runCatching null

            val probedSize = probeRemoteContentLength(candidate.downloadUrl)
            if (probedSize > 0L) {
                candidate.copy(sizeBytes = probedSize)
            } else {
                candidate
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun probeRemoteContentLength(initialUrl: String): Long = runCatching {
        var currentUrl = initialUrl
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val next = conn.getHeaderField("Location")
                    if (next.isNullOrBlank()) return@runCatching -1L
                    currentUrl = next
                } else if (code in 200..299) {
                    return@runCatching conn.contentLengthLong
                } else {
                    return@runCatching -1L
                }
            } finally {
                conn.disconnect()
            }
        }
        -1L
    }.getOrDefault(-1L)

    fun downloadApk(
        context: Context,
        release: GitHubReleaseUpdate,
        onProgress: (Int) -> Unit
    ): Result<File> = runCatching {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeName = release.assetName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { ReleaseVersionParser.formatApkFileName(release.tagName) }
        val targetFile = File(updatesDir, safeName)
        val tempFile = File(updatesDir, "$safeName.part")

        var currentUrl = release.downloadUrl
        var redirects = 0
        var connection: HttpURLConnection? = null

        try {
            while (redirects < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val nextLocation = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (nextLocation.isNullOrBlank()) {
                        throw IOException("Redirect without location")
                    }
                    currentUrl = nextLocation
                    redirects++
                } else {
                    connection = conn
                    break
                }
            }

            val conn = connection ?: throw IOException("Too many redirects")
            if (conn.responseCode !in 200..299) {
                throw IOException("HTTP ${conn.responseCode}")
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.sizeBytes
            var downloadedBytes = 0L
            var lastReportedPercent = -1

            onProgress(0)
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val percent = ((downloadedBytes * 100L) / totalBytes)
                                .toInt()
                                .coerceIn(0, 100)
                            if (percent != lastReportedPercent) {
                                lastReportedPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                    output.flush()
                }
            }

            onProgress(100)
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        } finally {
            connection?.disconnect()
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }
}
