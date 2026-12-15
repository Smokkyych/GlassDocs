package com.smokkych.glassdocs

import com.smokkych.glassdocs.core.ui.AppLocaleState
import com.smokkych.glassdocs.core.ui.loc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

sealed class UpdateCheckResult {
    data class UpdateAvailable(val tagName: String, val htmlUrl: String, val notes: String) : UpdateCheckResult()
    data class UpToDate(val current: String) : UpdateCheckResult()
    data class Failed(val reason: String) : UpdateCheckResult()
}

/**
 * Lightweight GitHub Releases update checker using standard HttpURLConnection (zero HTTP library bloat).
 */
class UpdateChecker(
    private val owner: String,
    private val repo: String,
    private val currentVersion: String
) {
    private val fallbackReleasesUrl = "https://github.com/$owner/$repo/releases"

    suspend fun checkLatestRelease(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val endpoint = "https://api.github.com/repos/$owner/$repo/releases/latest"
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "GlassDocs/$currentVersion")
            }
            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Failed("HTTP $code")
            }
            val body = conn.inputStream.use { readBoundedUtf8(it, MAX_RESPONSE_BYTES) }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val htmlUrl = validateReleaseUrl(json.optString("html_url", ""))
            val notes = json.optString("body", "").take(400)
            if (tag.isNotEmpty() && isNewerVersion(remoteRaw = tag, currentRaw = currentVersion)) {
                UpdateCheckResult.UpdateAvailable(tag, htmlUrl, notes)
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            UpdateCheckResult.Failed(e.localizedMessage ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Ensures the release link strictly points to https://github.com/<owner>/<repo>/...
     * preventing intent://, market://, file://, or phishing domain redirects.
     */
    internal fun validateReleaseUrl(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return fallbackReleasesUrl
        val uri = runCatching { URI(rawUrl.trim()).normalize() }.getOrNull() ?: return fallbackReleasesUrl
        val schemeOk = uri.scheme.equals("https", ignoreCase = true)
        val hostOk = uri.host.equals("github.com", ignoreCase = true)
        val expectedPrefix = "/$owner/$repo/"
        val pathOk = uri.path != null && uri.path.startsWith(expectedPrefix, ignoreCase = true)
        return if (schemeOk && hostOk && pathOk && uri.userInfo == null && uri.port == -1) {
            uri.toASCIIString()
        } else {
            fallbackReleasesUrl
        }
    }

    companion object {
        internal const val MAX_RESPONSE_BYTES = 256 * 1024

        /**
         * Semantic version comparison (major.minor.patch[-prerelease]).
         * Returns true strictly when [remoteRaw] is newer than [currentRaw].
         */
        internal fun isNewerVersion(remoteRaw: String, currentRaw: String): Boolean {
            val remote = parseSemver(remoteRaw) ?: return false
            val current = parseSemver(currentRaw) ?: return false
            val maxLen = maxOf(remote.core.size, current.core.size)
            for (i in 0 until maxLen) {
                val r = remote.core.getOrElse(i) { 0 }
                val c = current.core.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            // Same core version: stable (no prerelease) > prerelease; otherwise lexicographic prerelease compare
            return when {
                remote.preRelease == null && current.preRelease != null -> true
                remote.preRelease != null && current.preRelease == null -> false
                remote.preRelease != null && current.preRelease != null ->
                    remote.preRelease.compareTo(current.preRelease, ignoreCase = true) > 0
                else -> false
            }
        }

        private data class Semver(val core: List<Int>, val preRelease: String?)

        private fun parseSemver(raw: String): Semver? {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore('+')
            if (cleaned.isEmpty()) return null
            val dashIdx = cleaned.indexOf('-')
            val corePart = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
            val prePart = if (dashIdx >= 0) cleaned.substring(dashIdx + 1).takeIf { it.isNotBlank() } else null
            val nums = corePart.split('.').map { it.toIntOrNull() ?: return null }
            if (nums.isEmpty()) return null
            return Semver(nums, prePart)
        }

        internal fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
                if (total > maxBytes) {
                    throw IllegalStateException(
                        loc(
                            AppLocaleState.isEnglish,
                            "Ответ сервера превышает допустимый размер",
                            "Server response exceeds maximum allowed size"
                        )
                    )
                }
                out.write(buf, 0, n)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }
}
