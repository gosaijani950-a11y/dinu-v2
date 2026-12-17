package com.example.data.remote

import android.content.Context
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class AuthManager {
    companion object {
        private const val TAG = "AuthManager"
    }

    private val client = OkHttpClient()

    suspend fun signInWithSupabase(email: String, password: String): Result<String> = withContext(Dispatchers.IO) {
        val supabaseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY
        if (supabaseUrl.isBlank() || supabaseUrl.contains("your-supabase")) {
            return@withContext Result.success("guest_user_supabase")
        }
        try {
            val url = "$supabaseUrl/auth/v1/token?grant_type=password"
            val payload = JSONObject().apply {
                put("email", email)
                put("password", password)
            }.toString()

            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Supabase Auth error: $bodyStr"))
                }
                val json = JSONObject(bodyStr)
                val userObj = json.optJSONObject("user")
                val uid = userObj?.optString("id") ?: json.optString("access_token", "user_supabase")
                Result.success(uid)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
