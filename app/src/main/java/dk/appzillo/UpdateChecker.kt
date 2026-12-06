package dk.appzillo

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** En nyere version af appen der ligger på GitHub. */
data class AppUpdate(
    val versionName: String,
    val downloadUrl: String,
)

/**
 * Spørger GitHub om den seneste release af AppZillo og sammenligner med den installerede version.
 * Release-tags hedder "v0.1.<byggenummer>", og byggenummeret er det samme som appens versionCode.
 */
object UpdateChecker {
    private const val REPO = "magges1/AppZillo"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    const val RELEASES_PAGE = "https://github.com/$REPO/releases/latest"

    fun installedVersionCode(context: Context): Long {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return PackageInfoCompat.getLongVersionCode(info)
    }

    fun installedVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"

    /** Returnerer en opdatering hvis der findes en nyere, ellers null. Kaster en fejl hvis GitHub ikke kan nås. */
    suspend fun check(context: Context): AppUpdate? = withContext(Dispatchers.IO) {
        val connection = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "AppZillo-Android")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error("GitHub svarede ${connection.responseCode}")
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name") // fx "v0.1.12"
            val latestCode = tag.substringAfterLast('.').toLongOrNull() ?: return@withContext null
            if (latestCode <= installedVersionCode(context)) return@withContext null

            val assets = json.getJSONArray("assets")
            val apkUrl = (0 until assets.length())
                .map { assets.getJSONObject(it) }
                .firstOrNull { it.getString("name").endsWith(".apk") }
                ?.getString("browser_download_url")
                ?: RELEASES_PAGE
            AppUpdate(versionName = tag.removePrefix("v"), downloadUrl = apkUrl)
        } finally {
            connection.disconnect()
        }
    }
}
