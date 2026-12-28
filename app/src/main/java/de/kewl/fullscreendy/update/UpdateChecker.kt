package de.kewl.fullscreendy.update

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val version: String)

/** Feste Projekt-Adressen (GitHub, Unterstützen). */
object Repo {
    const val OWNER = "Glenn-Dandy"
    const val URL = "https://github.com/Glenn-Dandy/fullscreendy"
    const val ISSUES_NEW_URL = "$URL/issues/new"
    const val SUPPORT_URL = "https://paypal.me/GlennDandy"
    const val WEBSITE_LABEL = "wozise.de"
    const val WEBSITE_URL = "https://$WEBSITE_LABEL"
}

/**
 * Prüft die GitHub-Releases auf eine neuere Version. Für Dev-Builds werden auch
 * Pre-Releases berücksichtigt, für stabile Builds nur das „latest"-Release.
 * Netzwerkzugriff – nur aus einem IO-Kontext aufrufen.
 * Wirft eine Exception, wenn GitHub nicht erreichbar ist.
 */
object UpdateChecker {
    private const val API = "https://api.github.com/repos/Glenn-Dandy/fullscreendy/releases"

    /** Der rollende Dev-Tag heißt "dev-build"; die Version steht dann nur im APK-Namen. */
    private val APK_VERSION = Regex("""-(\d+\.\d+\.\d+(?:-dev\.\d+)?)(?:-release)?\.apk$""")

    fun check(currentVersion: String, includePrereleases: Boolean): UpdateInfo? {
        val releases = if (includePrereleases) {
            val arr = JSONArray(fetch("$API?per_page=30"))
            (0 until arr.length()).map { arr.getJSONObject(it) }.filterNot { it.optBoolean("draft") }
        } else {
            listOf(JSONObject(fetch("$API/latest")))
        }
        val newest = releases
            .mapNotNull { versionOf(it.optString("tag_name"), assetNames(it)) }
            .reduceOrNull { best, v -> if (isNewer(v, best)) v else best }
            ?: return null
        return if (isNewer(newest, currentVersion)) UpdateInfo(newest) else null
    }

    private fun assetNames(rel: JSONObject): List<String> {
        val assets = rel.optJSONArray("assets") ?: return emptyList()
        return (0 until assets.length()).map { assets.getJSONObject(it).optString("name") }
    }

    internal fun versionOf(tag: String, assets: List<String>): String? =
        if (tag.startsWith("v")) tag.removePrefix("v")
        else assets.firstNotNullOfOrNull { APK_VERSION.find(it)?.groupValues?.get(1) }

    internal fun isNewer(a: String, b: String): Boolean = greater(parse(a), parse(b))

    private fun fetch(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "FullScreendy")
        }
        return try {
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** Version -> (major, minor, patch, devN). Stabil hat devN = MAX (steht "nach" allen dev). */
    private fun parse(v: String): List<Int> {
        val s = v.removePrefix("v").trim()
        val idx = s.indexOf("-dev.")
        val core = if (idx >= 0) s.substring(0, idx) else s
        val dev = if (idx >= 0) s.substring(idx + 5).toIntOrNull() ?: 0 else Int.MAX_VALUE
        val p = core.split(".")
        return listOf(
            p.getOrNull(0)?.toIntOrNull() ?: 0,
            p.getOrNull(1)?.toIntOrNull() ?: 0,
            p.getOrNull(2)?.toIntOrNull() ?: 0,
            dev
        )
    }

    private fun greater(a: List<Int>, b: List<Int>): Boolean {
        for (i in 0 until 4) if (a[i] != b[i]) return a[i] > b[i]
        return false
    }
}
