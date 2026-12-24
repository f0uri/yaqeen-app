package com.user.yaqeen.data

import android.content.Context
import com.user.yaqeen.prayer.CalcMethod

object Prefs {
    private fun prefs(context: Context) =
        context.getSharedPreferences("yaqeen", Context.MODE_PRIVATE)

    /** Last local progress/settings change, for Drive sync merging. */
    fun progressUpdatedAt(context: Context) =
        prefs(context).getLong("progress_updated_at", 0L)
    fun setProgressUpdatedAt(context: Context, value: Long) =
        prefs(context).edit().putLong("progress_updated_at", value).apply()
    private fun touch(context: Context) =
        setProgressUpdatedAt(context, System.currentTimeMillis())

    /** Signed-in Google account (null = guest). Progress itself stays local. */
    fun accountEmail(context: Context) = prefs(context).getString("account_email", null)
    fun accountName(context: Context) = prefs(context).getString("account_name", null)
    fun setAccount(context: Context, email: String?, name: String?) =
        prefs(context).edit().putString("account_email", email)
            .putString("account_name", name).apply()

    fun method(context: Context): CalcMethod =
        runCatching { CalcMethod.valueOf(prefs(context).getString("method", "MOROCCO")!!) }
            .getOrDefault(CalcMethod.MOROCCO)
    fun setMethod(context: Context, method: CalcMethod) =
        prefs(context).edit().putString("method", method.name).apply().also { touch(context) }

    fun hanafiAsr(context: Context) = prefs(context).getBoolean("hanafi_asr", false)
    fun setHanafiAsr(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean("hanafi_asr", value).apply().also { touch(context) }

    fun adhanEnabled(context: Context) = prefs(context).getBoolean("adhan", true)
    fun setAdhanEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean("adhan", value).apply().also { touch(context) }

    fun darkTheme(context: Context) = prefs(context).getBoolean("dark", false)
    fun setDarkTheme(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean("dark", value).apply()

    /** Stored location; defaults to Marrakech until the user grants location. */
    fun latitude(context: Context) =
        prefs(context).getFloat("lat", 31.6295f).toDouble()
    fun longitude(context: Context) =
        prefs(context).getFloat("lng", -7.9811f).toDouble()
    fun cityLabel(context: Context) =
        prefs(context).getString("city", "مراكش") ?: "مراكش"
    fun setLocation(context: Context, lat: Double, lng: Double, label: String) =
        prefs(context).edit().putFloat("lat", lat.toFloat())
            .putFloat("lng", lng.toFloat()).putString("city", label).apply()

    fun lastSurah(context: Context) = prefs(context).getInt("last_surah", 1)
    fun lastAyah(context: Context) = prefs(context).getInt("last_ayah", 1)
    /** Preview theme name; burgundy is the load default like the preview. */
    fun theme(context: Context) = prefs(context).getString("theme", "burgundy") ?: "burgundy"
    fun setTheme(context: Context, value: String) =
        prefs(context).edit().putString("theme", value).apply().also { touch(context) }

    fun setLastRead(context: Context, surah: Int, ayah: Int) =
        prefs(context).edit().putInt("last_surah", surah).putInt("last_ayah", ayah).apply().also { touch(context) }
}
