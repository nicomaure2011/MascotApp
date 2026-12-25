package com.example.util

import com.example.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AvailableUpdate(
  val versionCode: Int,
  val versionName: String,
  val notes: String,
  val downloadUrl: String,
)

object AppUpdateChecker {
  suspend fun checkForUpdate(): AvailableUpdate? = withContext(Dispatchers.IO) {
    val repo = BuildConfig.GITHUB_REPO.trim()
    if (repo.isEmpty() || !repo.contains("/")) return@withContext null

    var connection: HttpURLConnection? = null
    try {
      val url = URL("https://api.github.com/repos/$repo/releases/latest")
      connection =
        (url.openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 7000
          readTimeout = 7000
          setRequestProperty("Accept", "application/vnd.github+json")
          setRequestProperty("User-Agent", "MascotApp/${BuildConfig.VERSION_NAME}")
        }
      if (connection.responseCode !in 200..299) return@withContext null

      val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
      val json = JSONObject(bodyText)
      val tagName = json.optString("tag_name").trim()
      val remoteVersionCode = parseVersionCode(tagName)
      if (remoteVersionCode <= BuildConfig.VERSION_CODE) return@withContext null

      val htmlUrl = json.optString("html_url").trim()
      var apkUrl = ""
      val assets = json.optJSONArray("assets")
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name")
          if (name.endsWith(".apk", ignoreCase = true)) {
            apkUrl = asset.optString("browser_download_url").trim()
            if (name.equals("MascotApp.apk", ignoreCase = true)) break
          }
        }
      }
      val downloadUrl = apkUrl.ifEmpty { htmlUrl }
      if (downloadUrl.isEmpty() || !downloadUrl.startsWith("https://")) return@withContext null

      val versionName = tagName.removePrefix("v").ifBlank { "1.0.$remoteVersionCode" }
      val notes = json.optString("body").trim().take(400)
      AvailableUpdate(
        versionCode = remoteVersionCode,
        versionName = versionName,
        notes = notes,
        downloadUrl = downloadUrl,
      )
    } catch (_: Exception) {
      null
    } finally {
      connection?.disconnect()
    }
  }

  private fun parseVersionCode(tagName: String): Int {
    val clean = tagName.trim().removePrefix("v").removePrefix("V")
    val lastPart = clean.substringAfterLast('.')
    return lastPart.filter { it.isDigit() }.toIntOrNull() ?: 0
  }
}
