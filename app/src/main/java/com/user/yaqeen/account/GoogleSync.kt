package com.user.yaqeen.account

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.user.yaqeen.data.Prefs
import com.user.yaqeen.prayer.CalcMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Optional Google sign-in + progress sync to the user's own Google Drive
 * appDataFolder (hidden per-app space). The app is fully usable as a guest
 * offline; signing in only adds backup/transfer of progress. Guest progress
 * is merged, never overwritten: furthest reading position wins, settings
 * come from whichever side was updated most recently.
 */
object GoogleSync {
    /**
     * Web OAuth client ID from Google Cloud Console
     * (APIs & Services > Credentials > OAuth 2.0 Client IDs > Web client).
     * Fill this in to enable sign-in; while empty the UI shows a toast
     * instead of crashing. An Android OAuth client (package com.user.yaqeen
     * + signing SHA-1) must also exist in the same project, and the
     * Google Drive API must be enabled.
     */
    const val GOOGLE_WEB_CLIENT_ID = "571342728506-jcbvc5os25r21na4le021geiqtq5nd5n.apps.googleusercontent.com"

    private const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val FILE_NAME = "yaqeen-progress.json"
    private val http = OkHttpClient()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    val isConfigured: Boolean get() = GOOGLE_WEB_CLIENT_ID.isNotBlank()

    fun client(context: Context): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DRIVE_SCOPE))
            .apply { if (isConfigured) requestIdToken(GOOGLE_WEB_CLIENT_ID) }
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    fun signInIntent(context: Context): Intent = client(context).signInIntent

    fun lastAccount(context: Context): GoogleSignInAccount? =
        GoogleSignIn.getLastSignedInAccount(context)

    suspend fun signOut(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            com.google.android.gms.tasks.Tasks.await(client(context).signOut())
        }
        Prefs.setAccount(context, null, null)
    }

    /** Local progress snapshot (guest or signed-in, same shape). */
    fun localProgress(context: Context): JSONObject = JSONObject().apply {
        put("version", 1)
        put("updatedAt", Prefs.progressUpdatedAt(context))
        put("lastSurah", Prefs.lastSurah(context))
        put("lastAyah", Prefs.lastAyah(context))
        put("theme", Prefs.theme(context))
        put("method", Prefs.method(context).name)
        put("hanafiAsr", Prefs.hanafiAsr(context))
        put("adhan", Prefs.adhanEnabled(context))
        put("dark", Prefs.darkTheme(context))
        put("lat", Prefs.latitude(context))
        put("lng", Prefs.longitude(context))
        put("city", Prefs.cityLabel(context))
    }

    /**
     * Merge remote into local: furthest reading (surah, then ayah) always
     * wins so guest progress is never lost; settings come from the side
     * with the newer updatedAt. Returns the merged snapshot.
     */
    fun merge(local: JSONObject, remote: JSONObject?): JSONObject {
        if (remote == null) return local
        val localNewer = local.optLong("updatedAt") >= remote.optLong("updatedAt")
        val base = JSONObject((if (localNewer) local else remote).toString())
        val ls = local.optInt("lastSurah", 1); val la = local.optInt("lastAyah", 1)
        val rs = remote.optInt("lastSurah", 1); val ra = remote.optInt("lastAyah", 1)
        if (rs > ls || (rs == ls && ra > la)) {
            base.put("lastSurah", rs); base.put("lastAyah", ra)
        } else {
            base.put("lastSurah", ls); base.put("lastAyah", la)
        }
        base.put("updatedAt", maxOf(local.optLong("updatedAt"), remote.optLong("updatedAt")))
        return base
    }

    fun applyProgress(context: Context, progress: JSONObject) {
        Prefs.setLastRead(context, progress.optInt("lastSurah", 1),
            progress.optInt("lastAyah", 1))
        progress.optString("theme").takeIf { it.isNotBlank() }
            ?.let { Prefs.setTheme(context, it) }
        runCatching { CalcMethod.valueOf(progress.optString("method")) }
            .getOrNull()?.let { Prefs.setMethod(context, it) }
        if (progress.has("hanafiAsr")) Prefs.setHanafiAsr(context, progress.optBoolean("hanafiAsr"))
        if (progress.has("adhan")) Prefs.setAdhanEnabled(context, progress.optBoolean("adhan"))
        if (progress.has("dark")) Prefs.setDarkTheme(context, progress.optBoolean("dark"))
        if (progress.has("lat") && progress.has("lng")) {
            Prefs.setLocation(context, progress.optDouble("lat"),
                progress.optDouble("lng"), progress.optString("city", "مراكش"))
        }
        Prefs.setProgressUpdatedAt(context, progress.optLong("updatedAt"))
    }

    /**
     * Full sync: download remote (if any), merge with local, apply locally,
     * upload merged back to Drive appDataFolder. Returns true on success.
     */
    suspend fun sync(context: Context): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val account = lastAccount(context)?.account ?: return@runCatching false
            val token = GoogleAuthUtil.getToken(context, account, "oauth2:$DRIVE_SCOPE")
            val fileId = findFile(token)
            val remote = fileId?.let { download(token, it) }
            val merged = merge(localProgress(context), remote)
            applyProgress(context, merged)
            upload(token, fileId, merged)
            true
        }.getOrDefault(false)
    }

    private fun auth(request: Request.Builder, token: String) =
        request.header("Authorization", "Bearer $token")

    private fun findFile(token: String): String? {
        val q = URLEncoder.encode("name='$FILE_NAME'", "UTF-8")
        val url = "https://www.googleapis.com/drive/v3/files" +
            "?spaces=appDataFolder&q=$q&fields=files(id,name)"
        http.newCall(auth(Request.Builder().url(url), token).build()).execute().use { res ->
            if (!res.isSuccessful) return null
            val files = JSONObject(res.body?.string() ?: "{}").optJSONArray("files")
            return if (files != null && files.length() > 0)
                files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() } else null
        }
    }

    private fun download(token: String, fileId: String): JSONObject? {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        http.newCall(auth(Request.Builder().url(url), token).build()).execute().use { res ->
            if (!res.isSuccessful) return null
            return runCatching { JSONObject(res.body?.string() ?: "") }.getOrNull()
        }
    }

    private fun upload(token: String, fileId: String?, progress: JSONObject) {
        val body = progress.toString().toRequestBody(jsonType)
        val request = if (fileId != null) {
            auth(Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media")
                .patch(body), token).build()
        } else {
            val metadata = JSONObject().apply {
                put("name", FILE_NAME)
                put("parents", org.json.JSONArray().put("appDataFolder"))
            }.toString().toRequestBody(jsonType)
            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metadata).addPart(body).build()
            auth(Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                .post(multipart), token).build()
        }
        http.newCall(request).execute().use { res ->
            check(res.isSuccessful) { "Drive upload failed: ${res.code}" }
        }
    }
}
