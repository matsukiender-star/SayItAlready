package com.matsukiender.diloya.update

import org.json.JSONArray
import org.json.JSONObject

/** Una versión publicada en los releases de GitHub, con su APK. */
data class AppRelease(
    val version: String,
    val prerelease: Boolean,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    /** Huella del APK en minúsculas (el «digest» de GitHub), o null si no viene. */
    val sha256: String?,
    /** El archivo .sha256 que publica el workflow, por si GitHub no da el digest. */
    val sha256Url: String?,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("version", version)
        .put("prerelease", prerelease)
        .put("notes", notes)
        .put("apkName", apkName)
        .put("apkUrl", apkUrl)
        .put("apkSize", apkSize)
        .put("sha256", sha256 ?: JSONObject.NULL)
        .put("sha256Url", sha256Url ?: JSONObject.NULL)

    companion object {
        fun fromJson(o: JSONObject) = AppRelease(
            version = o.getString("version"),
            prerelease = o.optBoolean("prerelease"),
            notes = o.optString("notes"),
            apkName = o.getString("apkName"),
            apkUrl = o.getString("apkUrl"),
            apkSize = o.optLong("apkSize"),
            sha256 = o.optString("sha256").takeIf { it.isNotEmpty() && it != "null" },
            sha256Url = o.optString("sha256Url").takeIf { it.isNotEmpty() && it != "null" },
        )
    }
}

/**
 * Lectura de la API de releases y comparación de versiones. Todo puro, sin
 * red ni Android, para probarlo en la JVM.
 */
object Releases {
    const val API = "https://api.github.com/repos/matsukiender-star/SayItAlready/releases?per_page=20"

    private val HEX64 = Regex("^[0-9a-f]{64}$")

    /** Releases publicados con un APK; ignora borradores y los que no traen APK. */
    fun parse(json: String): List<AppRelease> {
        val arr = JSONArray(json)
        return (0 until arr.length()).mapNotNull { i ->
            val r = arr.getJSONObject(i)
            if (r.optBoolean("draft")) return@mapNotNull null
            val tag = r.optString("tag_name")
            val version = normalize(tag) ?: return@mapNotNull null
            val assets = r.optJSONArray("assets") ?: JSONArray()
            val list = (0 until assets.length()).map { assets.getJSONObject(it) }
            val apk = list.firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) } ?: return@mapNotNull null
            val apkName = apk.getString("name")
            val digest = apk.optString("digest").removePrefix("sha256:").lowercase().takeIf { HEX64.matches(it) }
            val sumFile = list.firstOrNull { it.optString("name").equals("$apkName.sha256", ignoreCase = true) }
            AppRelease(
                version = version,
                prerelease = r.optBoolean("prerelease"),
                notes = r.optString("body").replace("\r\n", "\n").trim(),
                apkName = apkName,
                apkUrl = apk.getString("browser_download_url"),
                apkSize = apk.optLong("size"),
                sha256 = digest,
                sha256Url = sumFile?.optString("browser_download_url"),
            )
        }
    }

    /**
     * La versión más nueva que la instalada. Los prereleases solo cuentan
     * con «Recibir versiones de prueba» encendido.
     */
    fun pickUpdate(releases: List<AppRelease>, current: String, includePrereleases: Boolean): AppRelease? {
        val now = normalize(current) ?: return null
        return releases
            .filter { includePrereleases || !it.prerelease }
            .filter { compare(it.version, now) > 0 }
            .maxWithOrNull { a, b -> compare(a.version, b.version) }
    }

    /** Primera palabra del archivo .sha256 («huella  nombre»), validada. */
    fun parseSumFile(text: String): String? =
        text.trim().split(Regex("\\s+")).firstOrNull()?.lowercase()?.takeIf { HEX64.matches(it) }

    /** «v3.0.0-rc3» o «3.0.0-rc3-debug» → «3.0.0-rc3». Null si no parece versión. */
    fun normalize(raw: String): String? {
        val v = raw.trim().removePrefix("v").removePrefix("V").removeSuffix("-debug")
        return v.takeIf { Regex("^\\d+(\\.\\d+){0,2}(-[0-9A-Za-z.]+)?$").matches(it) }
    }

    /** Orden de versiones tipo semver: 3.0.0-rc2 < 3.0.0-rc10 < 3.0.0 < 3.0.1. */
    fun compare(a: String, b: String): Int {
        val (coreA, preA) = split(a)
        val (coreB, preB) = split(b)
        for (i in 0 until 3) {
            val c = coreA.getOrElse(i) { 0 }.compareTo(coreB.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        if (preA == null && preB == null) return 0
        if (preA == null) return 1
        if (preB == null) return -1
        return comparePre(preA, preB)
    }

    private fun split(v: String): Pair<List<Int>, String?> {
        val clean = normalize(v) ?: v
        val dash = clean.indexOf('-')
        val core = if (dash < 0) clean else clean.substring(0, dash)
        val pre = if (dash < 0) null else clean.substring(dash + 1)
        return core.split('.').map { it.toIntOrNull() ?: 0 } to pre
    }

    /** «rc2» contra «rc10»: compara letras y números por separado. */
    private fun comparePre(a: String, b: String): Int {
        val pa = Regex("\\d+|\\D+").findAll(a).map { it.value }.toList()
        val pb = Regex("\\d+|\\D+").findAll(b).map { it.value }.toList()
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrNull(i) ?: return -1
            val y = pb.getOrNull(i) ?: return 1
            val nx = x.toIntOrNull()
            val ny = y.toIntOrNull()
            val c = if (nx != null && ny != null) nx.compareTo(ny) else x.compareTo(y)
            if (c != 0) return c
        }
        return 0
    }
}
