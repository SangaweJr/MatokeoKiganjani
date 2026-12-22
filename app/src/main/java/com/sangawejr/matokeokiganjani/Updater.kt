package com.sangawejr.matokeokiganjani

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Sasisho za OTA kupitia GitHub Releases.
 *
 * Inaangalia release ya mwisho (latest) kwenye repo. Ikiwa tag (kwa mfano v2.0.6)
 * ni kubwa kuliko toleo lililopo, inamwonyesha mtumiaji dialog, inapakua APK
 * iliyosainiwa, kisha inafungua kisakinishi cha Android.
 */
class Updater(private val activity: Activity) {

    companion object {
        // BADILISHA hizi mbili ziwe jina lako la GitHub na jina la repo
        const val GITHUB_OWNER = "SangaweJr"
        const val GITHUB_REPO = "MatokeoKiganjani"
        private const val LATEST_API =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    }

    private val executor = Executors.newSingleThreadExecutor()

    fun checkForUpdate(userInitiated: Boolean = false) {
        executor.execute {
            try {
                val conn = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
                    setRequestProperty("Accept", "application/vnd.github+json")
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }
                if (conn.responseCode != 200) {
                    notifyNoUpdate(userInitiated)
                    return@execute
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val remote = json.getString("tag_name").removePrefix("v")
                if (compareVersions(remote, currentVersion()) <= 0) {
                    notifyNoUpdate(userInitiated)
                    return@execute
                }

                val assets = json.getJSONArray("assets")
                val apkUrl = (0 until assets.length())
                    .map { assets.getJSONObject(it) }
                    .firstOrNull { it.getString("name").endsWith(".apk") }
                    ?.getString("browser_download_url")
                if (apkUrl == null) {
                    notifyNoUpdate(userInitiated)
                    return@execute
                }

                val notes = json.optString("body", "")
                activity.runOnUiThread { askToUpdate(remote, apkUrl, notes) }
            } catch (e: Exception) {
                if (userInitiated) {
                    activity.runOnUiThread { toast("Imeshindikana kuangalia sasisho. Angalia intaneti.") }
                }
            }
        }
    }

    private fun askToUpdate(version: String, url: String, notes: String) {
        if (activity.isFinishing) return
        AlertDialog.Builder(activity)
            .setTitle("Sasisho jipya: $version")
            .setMessage(
                if (notes.isBlank()) "Toleo jipya limepatikana. Ungependa kulisasisha sasa?"
                else notes
            )
            .setPositiveButton("Sasisha") { _, _ -> download(version, url) }
            .setNegativeButton("Baadaye", null)
            .show()
    }

    private fun download(version: String, url: String) {
        val progress = AlertDialog.Builder(activity)
            .setTitle("Inapakua sasisho $version...")
            .setMessage("Tafadhali subiri")
            .setCancelable(false)
            .show()

        executor.execute {
            try {
                val dir = File(activity.getExternalFilesDir(null), "updates").apply { mkdirs() }
                val target = File(dir, "update.apk")
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 60_000
                }
                conn.inputStream.use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
                activity.runOnUiThread {
                    progress.dismiss()
                    install(target)
                }
            } catch (e: Exception) {
                activity.runOnUiThread {
                    progress.dismiss()
                    toast("Kupakua sasisho kumeshindikana. Jaribu tena.")
                }
            }
        }
    }

    private fun install(apk: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !activity.packageManager.canRequestPackageInstalls()
        ) {
            toast("Ruhusu 'Install unknown apps' kwa Matokeo, kisha rudi ujaribu tena.")
            activity.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activity.packageName}")
                )
            )
            return
        }
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activity.startActivity(intent)
    }

    private fun notifyNoUpdate(userInitiated: Boolean) {
        if (userInitiated) activity.runOnUiThread { toast("Uko kwenye toleo la karibuni.") }
    }

    private fun currentVersion(): String =
        activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "0"

    private fun compareVersions(a: String, b: String): Int {
        val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun toast(msg: String) = Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
}
