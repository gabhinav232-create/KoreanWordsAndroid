package com.abhinav.koreanwords

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import kotlin.math.abs

data class KoreanWord(val id: Int, val day: Int, val korean: String, val english: String, val category: String)

object WordRepository {
    @Volatile private var cache: List<KoreanWord>? = null

    fun all(context: Context): List<KoreanWord> {
        cache?.let { return it }
        val raw = context.assets.open("words.json").bufferedReader("UTF-8").use { it.readText() }
        val arr = JSONArray(raw)
        val list = ArrayList<KoreanWord>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(KoreanWord(o.getInt("id"), o.getInt("day"), o.getString("ko"), o.getString("en"), o.getString("category")))
        }
        cache = list
        return list
    }

    fun daily(context: Context): KoreanWord {
        val words = all(context)
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return words[abs(day * 37) % words.size]
    }

    fun rotating(context: Context): KoreanWord {
        val words = all(context)
        val halfHourBucket = System.currentTimeMillis() / (30L * 60L * 1000L)
        val offset = context.getSharedPreferences("korean_widget", Context.MODE_PRIVATE).getInt("offset", 0)
        val word = words[((halfHourBucket + offset) % words.size).toInt()]
        recordShown(context, word, "widget")
        return word
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** Stores each distinct word shown by the widget or lock-screen wallpaper for the current day. */
    fun recordShown(context: Context, word: KoreanWord, source: String) {
        val prefs = context.getSharedPreferences("shown_words_history", Context.MODE_PRIVATE)
        val root = try { JSONObject(prefs.getString("days", "{}") ?: "{}") } catch (_: Exception) { JSONObject() }
        val key = todayKey()
        val day = root.optJSONArray(key) ?: JSONArray().also { root.put(key, it) }
        var exists = false
        for (i in 0 until day.length()) if (day.optJSONObject(i)?.optInt("id", -1) == word.id) exists = true
        if (!exists) {
            day.put(JSONObject().put("id", word.id).put("ko", word.korean).put("en", word.english)
                .put("day", word.day).put("category", word.category).put("source", source)
                .put("shownAt", System.currentTimeMillis()))
        }
        // Keep the most recent 90 calendar-day buckets to keep local storage small.
        val keys = mutableListOf<String>()
        val it = root.keys()
        while (it.hasNext()) keys.add(it.next())
        keys.sorted().dropLast(90).forEach { root.remove(it) }
        prefs.edit().putString("days", root.toString()).apply()
    }

    fun shownTodayJson(context: Context): String {
        val prefs = context.getSharedPreferences("shown_words_history", Context.MODE_PRIVATE)
        val root = try { JSONObject(prefs.getString("days", "{}") ?: "{}") } catch (_: Exception) { JSONObject() }
        return root.optJSONArray(todayKey())?.toString() ?: "[]"
    }

    fun shownTodayCount(context: Context): Int = try { JSONArray(shownTodayJson(context)).length() } catch (_: Exception) { 0 }
}
