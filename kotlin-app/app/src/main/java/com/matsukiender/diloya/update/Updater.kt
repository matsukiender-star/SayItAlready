package com.matsukiender.diloya.update

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

sealed interface CheckResult {
    data object Offline : CheckResult
    data object UpToDate : CheckResult
    data class Available(val release: AppRelease) : CheckResult
    data object Failed : CheckResult
}

sealed interface DownloadResult {
    data class Ready(val apk: File) : DownloadResult
    /** La huella no coincide: el archivo ya se borró. */
    data object BadHash : DownloadResult
    /** Es otra app o se firmó con otra llave: Android no la instalaría encima. */
    data object WrongApp : DownloadResult
    data object Failed : DownloadResult
}

/**
 * La única conexión de la app: consulta los releases de GitHub y baja el APK.
 * Sin cuentas ni datos del usuario. Todo corre fuera del hilo principal y
 * cualquier fallo se devuelve como resultado, nunca como excepción.
 */
class Updater(private val context: Context) {
    private val dir = File(context.cacheDir, "updates")

    fun currentVersion(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")

    fun online(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    suspend fun check(includePrereleases: Boolean): CheckResult = withContext(Dispatchers.IO) {
        if (!online()) return@withContext CheckResult.Offline
        runCatching {
            val json = get(Releases.API, api = true).bufferedReader().use { it.readText() }
            val release = Releases.pickUpdate(Releases.parse(json), currentVersion(), includePrereleases)
            if (release == null) CheckResult.UpToDate else CheckResult.Available(release)
        }.getOrDefault(CheckResult.Failed)
    }

    /** Baja el APK, comprueba su sha256 y que sea esta misma app con la misma llave. */
    suspend fun download(release: AppRelease, onProgress: (Float) -> Unit): DownloadResult = withContext(Dispatchers.IO) {
        try {
            val expected = release.sha256
                ?: release.sha256Url?.let { url -> Releases.parseSumFile(get(url).bufferedReader().use { it.readText() }) }
                ?: return@withContext DownloadResult.Failed // sin huella no se instala nada
            dir.deleteRecursively()
            dir.mkdirs()
            val file = File(dir, "DiloYa-${release.version}.apk")
            val digest = MessageDigest.getInstance("SHA-256")
            val conn = open(release.apkUrl)
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSize
            conn.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        done += n
                        if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != expected) {
                file.delete()
                return@withContext DownloadResult.BadHash
            }
            if (!sameApp(file)) {
                file.delete()
                return@withContext DownloadResult.WrongApp
            }
            DownloadResult.Ready(file)
        } catch (e: kotlinx.coroutines.CancellationException) {
            dir.deleteRecursively()
            throw e
        } catch (_: Exception) {
            dir.deleteRecursively()
            DownloadResult.Failed
        }
    }

    /** Mismo paquete y, cuando Android deja leerlo, misma llave de firma. */
    private fun sameApp(apk: File): Boolean {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(apk.path, flags) ?: return false
        if (archive.packageName != context.packageName) return false
        val mine = pm.getPackageInfo(context.packageName, flags)
        val theirs = signatures(archive) ?: return true // Android 7-8 no siempre da la firma del archivo
        val ours = signatures(mine) ?: return true
        return theirs == ours
    }

    private fun signatures(info: android.content.pm.PackageInfo): Set<String>? {
        val sigs = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners
        else @Suppress("DEPRECATION") info.signatures
        if (sigs.isNullOrEmpty()) return null
        return sigs.map { s -> MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) } }.toSet()
    }

    private fun get(url: String, api: Boolean = false) = open(url, api).inputStream

    private fun open(url: String, api: Boolean = false): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 15_000
        conn.instanceFollowRedirects = true
        if (api) conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "DiloYa-Android")
        if (conn.responseCode !in 200..299) {
            conn.disconnect()
            error("HTTP ${conn.responseCode}")
        }
        return conn
    }
}
