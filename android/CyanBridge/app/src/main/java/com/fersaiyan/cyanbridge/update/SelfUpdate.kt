// SPDX-License-Identifier: Apache-2.0
package com.fersaiyan.cyanbridge.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.fersaiyan.cyanbridge.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Joaninha self-update, ported from PulseLoop's updater.
 *
 * Releases are tagged `v{versionName}+{versionCode}` (e.g. `v0.1.0+1`) on
 * [BuildConfig.GITHUB_REPO]. The integer after `+` is compared with the installed versionCode.
 * A download is installed only when:
 *  - it came over HTTPS,
 *  - it arrived whole,
 *  - its SHA-256 matches the release's `SHA256SUMS.txt` (no published sum, no install),
 *  - it is this package and is signed with the installed app's key.
 */
data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val changelog: String,
    val apkUrl: String,
    val apkSize: Long,
    val apkName: String,
    val sumsUrl: String?,
)

sealed class DownloadResult {
    data class Ready(val file: File) : DownloadResult()
    data object Failed : DownloadResult()
    data object ChecksumMismatch : DownloadResult()
    data object WrongSignature : DownloadResult()
}

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    /** Debug build, or inside the auto-check throttle window. */
    data object Skipped : UpdateCheckResult()
    data class Failed(val reason: String) : UpdateCheckResult()
}

object UpdateChecker {
    const val SUMS_ASSET = "SHA256SUMS.txt"
    private const val PREFS = "joaninha_self_update"
    private const val KEY_ETAG = "etag"
    private const val KEY_CACHED_RELEASE = "cachedReleaseJson"
    private const val KEY_LAST_CHECK = "lastCheckAt"

    /** Bounds GitHub traffic: auto-checks run on every launch and return to the app. */
    private const val AUTO_CHECK_INTERVAL_MS = 15 * 60_000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followSslRedirects(false)
        .build()

    /** Only the signed release build can install the next release over itself. */
    fun isSupported(): Boolean = !BuildConfig.DEBUG

    fun versionCodeFromTag(tag: String): Int? =
        tag.substringAfter('+', "").substringBefore('-').toIntOrNull()

    fun versionNameFromTag(tag: String): String = tag.removePrefix("v").substringBefore('+')

    fun sha256For(sums: String, fileName: String): String? = sums.lineSequence()
        .map { it.trim() }
        .mapNotNull { line ->
            val m = Regex("^([0-9a-fA-F]{64})\\s+\\*?(.+)$").find(line) ?: return@mapNotNull null
            m.groupValues[1].lowercase() to m.groupValues[2].trim()
        }
        .firstOrNull { it.second == fileName }
        ?.first

    fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Checks GitHub's latest release against the installed build. [force] skips the throttle and
     * the ETag cache. A 304 re-evaluates the cached release, so a dismissed update is offered again.
     */
    suspend fun check(context: Context, force: Boolean = false): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!isSupported()) return@withContext UpdateCheckResult.Skipped
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!force) {
            val last = prefs.getLong(KEY_LAST_CHECK, 0L)
            if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) return@withContext UpdateCheckResult.Skipped
        }
        val cached = prefs.getString(KEY_CACHED_RELEASE, null)
        val etag = if (!force && cached != null) prefs.getString(KEY_ETAG, null) else null
        val request = Request.Builder()
            .url("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .apply { etag?.let { header("If-None-Match", it) } }
            .build()
        val response = try {
            client.newCall(request).execute()
        } catch (_: Exception) {
            return@withContext UpdateCheckResult.Failed("network error")
        }
        response.use { resp ->
            val edit = prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis())
            val bodyText = when {
                resp.code == 304 -> cached
                resp.isSuccessful -> resp.body?.string()?.also {
                    edit.putString(KEY_ETAG, resp.header("ETag")).putString(KEY_CACHED_RELEASE, it)
                }
                else -> {
                    edit.apply()
                    return@withContext UpdateCheckResult.Failed("GitHub returned ${resp.code}")
                }
            }
            edit.apply()
            if (bodyText == null) return@withContext UpdateCheckResult.Failed("empty response")
            evaluate(bodyText)
        }
    }

    internal fun evaluate(bodyText: String, installedVersionCode: Int = BuildConfig.VERSION_CODE): UpdateCheckResult {
        val release = try {
            JSONObject(bodyText)
        } catch (_: Exception) {
            return UpdateCheckResult.Failed("unexpected response from GitHub")
        }
        if (release.optBoolean("draft") || release.optBoolean("prerelease")) return UpdateCheckResult.UpToDate
        val tag = release.optString("tag_name")
        val remoteCode = versionCodeFromTag(tag) ?: return UpdateCheckResult.UpToDate
        if (remoteCode <= installedVersionCode) return UpdateCheckResult.UpToDate

        val assets = release.optJSONArray("assets")
        val names = mutableListOf<Triple<String, String, Long>>()
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                names += Triple(a.optString("name"), a.optString("browser_download_url"), a.optLong("size"))
            }
        }
        val apks = names.filter { it.first.endsWith(".apk", ignoreCase = true) }
        val apk = apks.firstOrNull { a -> Build.SUPPORTED_ABIS.any { a.first.contains(it, ignoreCase = true) } }
            ?: apks.firstOrNull { it.first.contains("universal", ignoreCase = true) }
            ?: apks.firstOrNull()
            ?: return UpdateCheckResult.Failed("release has no APK asset")
        val body = release.optString("body").takeIf { it.isNotBlank() }
        return UpdateCheckResult.UpdateAvailable(
            UpdateInfo(
                versionName = versionNameFromTag(tag),
                versionCode = remoteCode,
                changelog = body ?: release.optString("name").ifBlank { "Nova versão disponível." },
                apkUrl = apk.second,
                apkSize = apk.third,
                apkName = apk.first,
                sumsUrl = names.firstOrNull { it.first == SUMS_ASSET }?.second,
            )
        )
    }

    /** Downloads to cacheDir/updates and verifies before anything may install it. */
    suspend fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): DownloadResult = withContext(Dispatchers.IO) {
        val sumsUrl = info.sumsUrl
        if (sumsUrl == null || !sumsUrl.startsWith("https://") || !info.apkUrl.startsWith("https://")) {
            return@withContext DownloadResult.ChecksumMismatch
        }
        val expected = try {
            downloadClient.newCall(Request.Builder().url(sumsUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext DownloadResult.Failed
                resp.body?.string()?.let { sha256For(it, info.apkName) }
            }
        } catch (_: Exception) {
            return@withContext DownloadResult.Failed
        } ?: return@withContext DownloadResult.ChecksumMismatch

        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "joaninha-${info.versionCode}.apk")
        try {
            downloadClient.newCall(Request.Builder().url(info.apkUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext DownloadResult.Failed
                val body = resp.body ?: return@withContext DownloadResult.Failed
                val total = body.contentLength().takeIf { it > 0 } ?: info.apkSize
                dir.listFiles()?.forEach { it.delete() }
                var downloaded = 0L
                body.byteStream().use { stream ->
                    out.outputStream().use { fos ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        while (stream.read(buf).also { read = it } != -1) {
                            ensureActive()
                            fos.write(buf, 0, read)
                            downloaded += read
                            if (total > 0) onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                if (total > 0 && downloaded != total) {
                    out.delete()
                    return@withContext DownloadResult.Failed
                }
            }
            if (sha256Hex(out) != expected) {
                out.delete()
                return@withContext DownloadResult.ChecksumMismatch
            }
            if (!ApkInstaller.matchesInstalledApp(context, out)) {
                out.delete()
                return@withContext DownloadResult.WrongSignature
            }
            DownloadResult.Ready(out)
        } catch (e: kotlinx.coroutines.CancellationException) {
            out.delete()
            throw e
        } catch (_: Exception) {
            out.delete()
            DownloadResult.Failed
        }
    }
}

object ApkInstaller {
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Same package, and the new APK's signers include the installed app's (key rotation allowed). */
    fun matchesInstalledApp(context: Context, apk: File): Boolean {
        val pm = context.packageManager
        val archive = archiveInfo(pm, apk) ?: return false
        if (archive.packageName != context.packageName) return false
        val installed = try {
            installedInfo(pm, context.packageName)
        } catch (_: Exception) {
            return false
        }
        val a = signatures(archive)
        val b = signatures(installed)
        return b.isNotEmpty() && a.containsAll(b)
    }

    @Suppress("DEPRECATION")
    private fun archiveInfo(pm: PackageManager, apk: File): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageArchiveInfo(apk.path, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            pm.getPackageArchiveInfo(apk.path, PackageManager.GET_SIGNATURES)
        }

    @Suppress("DEPRECATION")
    private fun installedInfo(pm: PackageManager, pkg: String): PackageInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
        }

    @Suppress("DEPRECATION")
    private fun signatures(info: PackageInfo): List<String> {
        val sigs: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.let { si ->
                if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
            }
        } else {
            info.signatures
        }
        return sigs?.map { it.toCharsString() } ?: emptyList()
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
