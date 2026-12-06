package dk.appzillo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

/**
 * Henter nyeste version af appen direkte fra GitHub Releases.
 *
 * Sikkerhed:
 *  - Kun HTTPS, og kun fra dette repos egne releases.
 *  - APK'ens SHA-256 tjekkes mod den checksum GitHub oplyser for filen.
 *  - Filen tjekkes for at være AppZillo (samme pakkenavn) og en nyere version.
 *  - Android selv nægter at installere opdateringen, hvis den ikke er signeret
 *    med samme nøgle som den installerede app.
 *
 * Vigtigt: Release-tag skal hedde v0.1.<versionCode> og filen AppZillo.apk
 * (det sørger .github/workflows/build.yml for).
 */
object Updater {
    private const val REPO = "magges1/AppZillo"
    private const val API_LATEST = "https://api.github.com/repos/$REPO/releases/latest"
    private const val ALLOWED_DOWNLOAD_PREFIX = "https://github.com/$REPO/releases/download/"
    private const val APK_NAME = "AppZillo.apk"

    data class Release(
        val versionCode: Long,
        val versionName: String,
        val apkUrl: String,
        val sha256: String?,
        val sizeBytes: Long,
    )

    fun installedVersionCode(context: Context): Long =
        PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))

    fun installedVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"

    /** Spørger GitHub om nyeste release. */
    suspend fun fetchLatest(): Release = withContext(Dispatchers.IO) {
        val conn = (URL(API_LATEST).openConnection() as HttpsURLConnection).apply {
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "AppZillo-Updater")
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        try {
            when (conn.responseCode) {
                200 -> Unit
                404 -> throw IOException("Der er ingen udgivet version endnu.")
                403, 429 -> throw IOException("GitHub siger 'for mange forsøg'. Prøv igen om lidt.")
                else -> throw IOException("GitHub svarede ${conn.responseCode}.")
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name") // fx v0.1.7
            val versionCode = tag.substringAfterLast('.').toLongOrNull()
                ?: throw IOException("Kunne ikke læse versionsnummeret fra '$tag'.")

            val assets = json.getJSONArray("assets")
            val asset = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.getString("name") == APK_NAME }
                ?: throw IOException("Den nyeste version har ingen $APK_NAME.")

            val url = asset.getString("browser_download_url")
            if (!url.startsWith(ALLOWED_DOWNLOAD_PREFIX)) {
                throw IOException("Afviste download fra en ukendt adresse.")
            }
            val digest = asset.optString("digest", "")
            Release(
                versionCode = versionCode,
                versionName = tag.removePrefix("v"),
                apkUrl = url,
                sha256 = digest.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase(),
                sizeBytes = asset.optLong("size", -1),
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Henter APK'en til appens cache og tjekker den. [onProgress] får 0..1 (eller -1 hvis ukendt). */
    suspend fun download(context: Context, release: Release, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() } // ryd gamle downloads
            val file = File(dir, APK_NAME)

            val conn = (URL(release.apkUrl).openConnection() as HttpsURLConnection).apply {
                setRequestProperty("User-Agent", "AppZillo-Updater")
                instanceFollowRedirects = true // GitHub sender videre til sin egen fil-server (også HTTPS)
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            val sha = MessageDigest.getInstance("SHA-256")
            try {
                if (conn.responseCode != 200) throw IOException("Download fejlede (${conn.responseCode}).")
                if (conn.url.protocol != "https") throw IOException("Afviste download uden HTTPS.")
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.sizeBytes
                conn.inputStream.use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            sha.update(buf, 0, n)
                            read += n
                            onProgress(if (total > 0) read.toFloat() / total else -1f)
                        }
                    }
                }
            } catch (e: Exception) {
                file.delete()
                throw e
            } finally {
                conn.disconnect()
            }

            val actual = sha.digest().joinToString("") { "%02x".format(it) }
            if (release.sha256 != null && release.sha256 != actual) {
                file.delete()
                throw IOException("Filen var ikke ens med den på GitHub (checksum passer ikke). Prøv igen.")
            }

            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageArchiveInfo(file.path, 0)
            if (info == null || info.packageName != context.packageName) {
                file.delete()
                throw IOException("Den hentede fil er ikke AppZillo.")
            }
            if (PackageInfoCompat.getLongVersionCode(info) <= installedVersionCode(context)) {
                file.delete()
                throw IOException("Den hentede version er ikke nyere end den du har.")
            }
            file
        }

    /** Har brugeren tilladt at AppZillo må installere opdateringer? */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Åbner Androids indstilling "Installer ukendte apps" for AppZillo. */
    fun openInstallPermissionSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Starter Androids egen installations-dialog. */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
