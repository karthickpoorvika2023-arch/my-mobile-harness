package com.jarves.mh.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.jarves.mh.BuildConfig
import com.jarves.mh.R
import com.jarves.mh.ui.AppStrings
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import org.json.JSONObject

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val notes: String,
)

class AppUpdater(
    private val context: Context,
    /**
     * Optional manifest URL override. When non-empty, used in place of
     * [BuildConfig.APP_UPDATE_MANIFEST_URL] and [DEFAULT_GITHUB_RELEASES_API].
     */
    private val manifestUrlOverride: String = "",
) {
    private fun str(@androidx.annotation.StringRes id: Int, vararg args: Any): String =
        AppStrings.get(context, id, *args)

    fun check(): AppUpdateInfo? {
        val manifestUrl = manifestUrlOverride
            .ifBlank { BuildConfig.APP_UPDATE_MANIFEST_URL }
            .ifBlank { DEFAULT_GITHUB_RELEASES_API }
        if (!manifestUrl.startsWith("https://")) return null
        val connection = URL(manifestUrl).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/vnd.github+json, application/json")
            connection.setRequestProperty("User-Agent", "MH-Custom-Updater/${BuildConfig.VERSION_NAME}")
            val code = connection.responseCode
            check(code in 200..299) { "Update check failed (HTTP $code)" }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            if (root.has("tag_name") && root.has("assets")) {
                parseGitHubRelease(root)
            } else {
                parseLegacyManifest(root)
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseGitHubRelease(root: JSONObject): AppUpdateInfo? {
        val tagName = root.optString("tag_name").trim()
        val runMatch = RUN_NUMBER_REGEX.find(tagName) ?: return null
        val runNumber = runMatch.groupValues[1].toLongOrNull() ?: return null
        val versionCode = 100L + runNumber
        if (versionCode <= BuildConfig.VERSION_CODE) return null

        val assets = root.optJSONArray("assets") ?: return null
        var chosenApk: JSONObject? = null
        var chosenZip: JSONObject? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val state = asset.optString("state", "uploaded")
            if (state.isNotBlank() && !state.equals("uploaded", ignoreCase = true)) continue
            val name = asset.optString("name").lowercase()
            when {
                name.endsWith(".apk") && chosenApk == null -> chosenApk = asset
                name.endsWith(".zip") && chosenZip == null -> chosenZip = asset
            }
        }
        val selected = chosenApk ?: chosenZip ?: return null
        val downloadUrl = selected.optString("browser_download_url").trim()
        if (!downloadUrl.startsWith("https://")) return null

        val rawDigest = selected.optString("digest").trim()
        val sha = if (rawDigest.startsWith("sha256:", ignoreCase = true)) {
            rawDigest.substringAfter(":").lowercase()
        } else {
            ""
        }
        return AppUpdateInfo(
            versionCode = versionCode,
            versionName = tagName.removePrefix("v").ifBlank { versionCode.toString() },
            apkUrl = downloadUrl,
            sha256 = sha,
            sizeBytes = selected.optLong("size", -1L),
            notes = root.optString("body").trim(),
        )
    }

    private fun parseLegacyManifest(root: JSONObject): AppUpdateInfo? {
        val versionCode = root.optLong("versionCode")
        if (versionCode <= BuildConfig.VERSION_CODE) return null
        val artifact = root.optJSONObject("artifacts")?.optJSONObject(BuildConfig.APP_VARIANT)
            ?: root.optJSONObject(BuildConfig.APP_VARIANT)
            ?: root
        val url = artifact.optString("url").ifBlank { artifact.optString("apkUrl") }
        if (!url.startsWith("https://")) return null
        return AppUpdateInfo(
            versionCode = versionCode,
            versionName = root.optString("versionName", versionCode.toString()),
            apkUrl = url,
            sha256 = artifact.optString("sha256").lowercase(),
            sizeBytes = artifact.optLong("sizeBytes", -1L),
            notes = root.optString("notes"),
        )
    }

    /**
     * Returns the already-downloaded, verified APK file if it matches [info.versionCode]
     * and the installed app's package name & signing certificate — enabling 0-second instant install!
     */
    fun readyApkIfMatches(info: AppUpdateInfo): File? {
        val target = File(File(context.filesDir, "updates"), "mobile-harness-${BuildConfig.APP_VARIANT}.apk")
        if (!target.isFile || target.length() <= 0L) return null
        return runCatching {
            verifyApk(target, info.versionCode)
            target
        }.getOrNull()
    }

    fun download(info: AppUpdateInfo, progress: (Long, Long) -> Unit): File {
        readyApkIfMatches(info)?.let { ready ->
            progress(ready.length(), ready.length())
            return ready
        }
        val directory = File(context.filesDir, "updates").also { it.mkdirs() }
        val isZipAsset = info.apkUrl.substringBefore('?').substringBefore('#').endsWith(".zip", ignoreCase = true)
        val downloadFile = File(
            directory,
            if (isZipAsset) "mobile-harness-${BuildConfig.APP_VARIANT}.zip.part"
            else "mobile-harness-${BuildConfig.APP_VARIANT}.apk.part",
        )
        val apkPart = File(directory, "mobile-harness-${BuildConfig.APP_VARIANT}.apk.part")
        val target = File(directory, "mobile-harness-${BuildConfig.APP_VARIANT}.apk")
        val connection = URL(info.apkUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 45_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "MH-Custom-Updater/${BuildConfig.VERSION_NAME}")
            val code = connection.responseCode
            check(code in 200..299) { str(R.string.rt_update_download_failed, code) }
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
            connection.inputStream.use { input ->
                downloadFile.outputStream().use { output ->
                    val buffer = ByteArray(128 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        progress(downloaded, total)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        if (info.sha256.isNotBlank()) {
            val actual = sha256(downloadFile)
            check(actual.equals(info.sha256, ignoreCase = true)) {
                downloadFile.delete()
                str(R.string.rt_update_checksum_failed)
            }
        }
        if (isZipAsset) {
            extractApkFromZip(downloadFile, apkPart)
            downloadFile.delete()
        }
        verifyApk(apkPart, info.versionCode)
        if (target.exists()) target.delete()
        check(apkPart.renameTo(target)) { str(R.string.rt_update_prepare_failed) }
        return target
    }

    private fun extractApkFromZip(zipFile: File, outApkFile: File) {
        var foundApk = false
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                    outApkFile.outputStream().buffered().use { out ->
                        zis.copyTo(out, bufferSize = 128 * 1024)
                    }
                    foundApk = true
                    break
                }
            }
        }
        check(foundApk && outApkFile.isFile && outApkFile.length() > 0L) {
            zipFile.delete()
            outApkFile.delete()
            str(R.string.rt_update_invalid_apk)
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyApk(apk: File, expectedVersionCode: Long) {
        // Android 9/10 archive parsing can leave signingInfo null, so also request the legacy
        // signatures and fall back to them rather than reporting a false key mismatch.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archive = context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: error(str(R.string.rt_update_invalid_apk))
        check(archive.packageName == context.packageName) { str(R.string.rt_update_package_mismatch) }
        val archiveVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) archive.longVersionCode else archive.versionCode.toLong()
        check(archiveVersion == expectedVersionCode && archiveVersion > BuildConfig.VERSION_CODE) { str(R.string.rt_update_version_mismatch) }
        val installed = context.packageManager.getPackageInfo(context.packageName, flags)
        val archiveSigners = signerDigests(archive)
        val installedSigners = signerDigests(installed)
        check(archiveSigners.isNotEmpty() && archiveSigners == installedSigners) { str(R.string.rt_update_signature_mismatch) }
    }

    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo): Set<String> {
        val signers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.takeIf { it.isNotEmpty() } ?: info.signatures
        } else {
            info.signatures
        }
        return signers.orEmpty().map { sha256(it.toByteArray()) }.toSet()
    }

    private fun sha256(file: File): String = file.inputStream().use { input ->
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(128 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    companion object {
        const val DEFAULT_GITHUB_RELEASES_API =
            "https://api.github.com/repos/karthickpoorvika2023-arch/my-mobile-harness/releases/latest"
        private val RUN_NUMBER_REGEX = Regex("""-run(\d+)""", RegexOption.IGNORE_CASE)
    }
}
