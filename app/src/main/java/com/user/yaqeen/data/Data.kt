package com.user.yaqeen.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.zip.GZIPInputStream

data class Surah(val number: Int, val name: String, val english: String,
                 val revelation: String, val ayahs: List<String>)
data class Dhikr(val text: String, val repeat: Int)
data class AthkarCategory(val id: Int, val title: String, val items: List<Dhikr>)

/** Bundled offline data. Quran text is displayed exactly as stored in the
 *  validated asset (AlQuran Cloud / Tanzil Uthmani) — never edited in code. */
object BundledData {
    @Volatile private var quranCache: List<Surah>? = null
    @Volatile private var athkarCache: List<AthkarCategory>? = null

    suspend fun quran(context: Context): List<Surah> = withContext(Dispatchers.IO) {
        quranCache?.let { return@withContext it }
        val root = JSONObject(readAsset(context, "quran.json"))
        val arr = root.getJSONArray("surahs")
        val list = ArrayList<Surah>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.getJSONObject(i)
            val ayahsArr = s.getJSONArray("ayahs")
            val ayahs = ArrayList<String>(ayahsArr.length())
            for (j in 0 until ayahsArr.length()) ayahs.add(ayahsArr.getString(j))
            list.add(Surah(s.getInt("n"), s.getString("name"), s.getString("en"),
                s.getString("rev"), ayahs))
        }
        check(list.size == 114) { "quran asset corrupted" }
        quranCache = list
        list
    }

    suspend fun athkar(context: Context): List<AthkarCategory> = withContext(Dispatchers.IO) {
        athkarCache?.let { return@withContext it }
        val root = JSONObject(readAsset(context, "athkar.json"))
        val arr = root.getJSONArray("categories")
        val list = ArrayList<AthkarCategory>(arr.length())
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            val itemsArr = c.getJSONArray("items")
            val items = ArrayList<Dhikr>(itemsArr.length())
            for (j in 0 until itemsArr.length()) {
                val it = itemsArr.getJSONObject(j)
                items.add(Dhikr(it.getString("text"), it.optInt("repeat", 1)))
            }
            list.add(AthkarCategory(c.getInt("id"), c.getString("title"), items))
        }
        athkarCache = list
        list
    }

    /** Plain UTF-8 JSON asset; falls back to a .gz variant if present. */
    private fun readAsset(context: Context, name: String): String =
        try {
            context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (e: java.io.IOException) {
            context.assets.open("$name.gz").use { input ->
                GZIPInputStream(input).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        }
}
