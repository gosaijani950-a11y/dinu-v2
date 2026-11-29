package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val isMandatory: Boolean,
    val downloadUrl: String,
    val releaseNotesHindi: String,
    val contentManifestVersion: Int
)

class AutoUpdateEngine(
    private val workerBaseUrl: String = ""
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdates(currentAppVersionCode: Int): AppReleaseInfo? = withContext(Dispatchers.IO) {
        if (workerBaseUrl.isBlank() || !workerBaseUrl.startsWith("http")) {
            return@withContext null
        }
        runCatching {
            val req = Request.Builder()
                .url("${workerBaseUrl.trimEnd('/')}/api/app/version")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = JSONObject(resp.body?.string().orEmpty())
                val remoteCode = json.optInt("versionCode", currentAppVersionCode)
                AppReleaseInfo(
                    latestVersionCode = remoteCode,
                    latestVersionName = json.optString("versionName", "2.0.0"),
                    isMandatory = json.optBoolean("mandatory", false),
                    downloadUrl = json.optString("downloadUrl", ""),
                    releaseNotesHindi = json.optString(
                        "releaseNotes",
                        "नए अल्ट्रा-एडवांस्ड हिंदी प्रश्न, 3D मॉडल्स और परफॉर्मेंस सुधार उपलब्ध हैं।"
                    ),
                    contentManifestVersion = json.optInt("contentManifestVersion", 1)
                )
            }
        }.getOrNull()
    }

    fun launchApkDownload(context: Context, downloadUrl: String) {
        if (downloadUrl.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
