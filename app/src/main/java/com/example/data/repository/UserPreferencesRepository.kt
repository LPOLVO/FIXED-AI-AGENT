package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.QuranBookmark
import org.json.JSONArray
import org.json.JSONObject

class UserPreferencesRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("noor_al_quran_prefs", Context.MODE_PRIVATE)

    fun saveLastRead(surahId: Int, surahName: String, ayahNumber: Int) {
        prefs.edit()
            .putInt("last_surah_id", surahId)
            .putString("last_surah_name", surahName)
            .putInt("last_ayah_number", ayahNumber)
            .putLong("last_read_time", System.currentTimeMillis())
            .apply()
    }

    fun getLastRead(): Triple<Int, String, Int>? {
        val id = prefs.getInt("last_surah_id", -1)
        if (id == -1) return null
        val name = prefs.getString("last_surah_name", "الفاتحة") ?: "الفاتحة"
        val ayah = prefs.getInt("last_ayah_number", 1)
        return Triple(id, name, ayah)
    }

    fun addBookmark(bookmark: QuranBookmark) {
        val bookmarks = getBookmarks().toMutableList()
        if (!bookmarks.any { it.surahId == bookmark.surahId && it.ayahNumber == bookmark.ayahNumber }) {
            bookmarks.add(0, bookmark)
            saveBookmarks(bookmarks)
        }
    }

    fun removeBookmark(surahId: Int, ayahNumber: Int) {
        val bookmarks = getBookmarks().toMutableList()
        bookmarks.removeAll { it.surahId == surahId && it.ayahNumber == ayahNumber }
        saveBookmarks(bookmarks)
    }

    fun isBookmarked(surahId: Int, ayahNumber: Int): Boolean {
        return getBookmarks().any { it.surahId == surahId && it.ayahNumber == ayahNumber }
    }

    fun getBookmarks(): List<QuranBookmark> {
        val jsonStr = prefs.getString("bookmarks_json", "[]") ?: "[]"
        val list = mutableListOf<QuranBookmark>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    QuranBookmark(
                        surahId = obj.getInt("surahId"),
                        surahName = obj.getString("surahName"),
                        ayahNumber = obj.getInt("ayahNumber"),
                        ayahText = obj.optString("ayahText", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    private fun saveBookmarks(bookmarks: List<QuranBookmark>) {
        val array = JSONArray()
        bookmarks.forEach {
            val obj = JSONObject()
            obj.put("surahId", it.surahId)
            obj.put("surahName", it.surahName)
            obj.put("ayahNumber", it.ayahNumber)
            obj.put("ayahText", it.ayahText)
            obj.put("timestamp", it.timestamp)
            array.put(obj)
        }
        prefs.edit().putString("bookmarks_json", array.toString()).apply()
    }

    fun toggleHadithBookmark(bookmark: com.example.data.model.HadithBookmark): List<com.example.data.model.HadithBookmark> {
        val list = getHadithBookmarks().toMutableList()
        val exists = list.any {
            it.collectionId == bookmark.collectionId &&
                it.sectionId == bookmark.sectionId &&
                it.hadithNumber == bookmark.hadithNumber
        }
        if (exists) {
            list.removeAll {
                it.collectionId == bookmark.collectionId &&
                    it.sectionId == bookmark.sectionId &&
                    it.hadithNumber == bookmark.hadithNumber
            }
        } else {
            list.add(0, bookmark)
        }
        saveHadithBookmarks(list)
        return list
    }

    fun getHadithBookmarks(): List<com.example.data.model.HadithBookmark> {
        val jsonStr = prefs.getString("hadith_bookmarks_json", "[]") ?: "[]"
        val list = mutableListOf<com.example.data.model.HadithBookmark>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    com.example.data.model.HadithBookmark(
                        collectionId = obj.getString("collectionId"),
                        sectionId = obj.getString("sectionId"),
                        sectionName = obj.optString("sectionName", ""),
                        hadithNumber = obj.getString("hadithNumber"),
                        text = obj.optString("text", ""),
                        grade = obj.optString("grade", "صحيح"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    private fun saveHadithBookmarks(bookmarks: List<com.example.data.model.HadithBookmark>) {
        val array = JSONArray()
        bookmarks.forEach {
            val obj = JSONObject()
            obj.put("collectionId", it.collectionId)
            obj.put("sectionId", it.sectionId)
            obj.put("sectionName", it.sectionName)
            obj.put("hadithNumber", it.hadithNumber)
            obj.put("text", it.text)
            obj.put("grade", it.grade)
            obj.put("timestamp", it.timestamp)
            array.put(obj)
        }
        prefs.edit().putString("hadith_bookmarks_json", array.toString()).apply()
    }

    var quranFontSize: Float
        get() = prefs.getFloat("quran_font_size", 26f)
        set(value) = prefs.edit().putFloat("quran_font_size", value).apply()

    var selectedReciterId: String
        get() = prefs.getString("selected_reciter_id", "ar.alafasy") ?: "ar.alafasy"
        set(value) = prefs.edit().putString("selected_reciter_id", value).apply()

    var selectedTranslationId: String
        get() = prefs.getString("selected_translation_id", "en.sahih") ?: "en.sahih"
        set(value) = prefs.edit().putString("selected_translation_id", value).apply()

    var tasbihLifetimeCount: Int
        get() = prefs.getInt("tasbih_lifetime", 0)
        set(value) = prefs.edit().putInt("tasbih_lifetime", value).apply()

    var prayerCityName: String
        get() = prefs.getString("prayer_city", "مكة المكرمة") ?: "مكة المكرمة"
        set(value) = prefs.edit().putString("prayer_city", value).apply()

    var prayerCityNameEn: String
        get() = prefs.getString("prayer_city_en", "Makkah") ?: "Makkah"
        set(value) = prefs.edit().putString("prayer_city_en", value).apply()

    var prayerCountryNameAr: String
        get() = prefs.getString("prayer_country_ar", "المملكة العربية السعودية") ?: "المملكة العربية السعودية"
        set(value) = prefs.edit().putString("prayer_country_ar", value).apply()

    var prayerCountryNameEn: String
        get() = prefs.getString("prayer_country_en", "Saudi Arabia") ?: "Saudi Arabia"
        set(value) = prefs.edit().putString("prayer_country_en", value).apply()

    var prayerTimeZoneId: String
        get() = prefs.getString("prayer_tz_id", "Asia/Riyadh") ?: "Asia/Riyadh"
        set(value) = prefs.edit().putString("prayer_tz_id", value).apply()

    var prayerCalcMethod: Int
        get() = prefs.getInt("prayer_calc_method", 4)
        set(value) = prefs.edit().putInt("prayer_calc_method", value).apply()

    var prayerScheduleCacheDate: String
        get() = prefs.getString("prayer_cache_date", "") ?: ""
        set(value) = prefs.edit().putString("prayer_cache_date", value).apply()

    var prayerScheduleCacheJson: String
        get() = prefs.getString("prayer_cache_json", "") ?: ""
        set(value) = prefs.edit().putString("prayer_cache_json", value).apply()

    var latitude: Double
        get() = prefs.getFloat("latitude", 21.4225f).toDouble()
        set(value) = prefs.edit().putFloat("latitude", value.toFloat()).apply()

    var longitude: Double
        get() = prefs.getFloat("longitude", 39.8262f).toDouble()
        set(value) = prefs.edit().putFloat("longitude", value.toFloat()).apply()

    var autoDownloadOnListen: Boolean
        get() = prefs.getBoolean("auto_download_on_listen", true)
        set(value) = prefs.edit().putBoolean("auto_download_on_listen", value).apply()

    var playbackSpeed: Float
        get() = prefs.getFloat("playback_speed", 1.0f)
        set(value) = prefs.edit().putFloat("playback_speed", value).apply()

    var repeatMode: Int
        get() = prefs.getInt("repeat_mode", 0) // 0: None/Continuous, 1: Repeat Ayah, 2: Repeat Surah
        set(value) = prefs.edit().putInt("repeat_mode", value).apply()

    var autoPlayNextSurah: Boolean
        get() = prefs.getBoolean("auto_play_next_surah", true)
        set(value) = prefs.edit().putBoolean("auto_play_next_surah", value).apply()

    var prayerRemindersEnabled: Boolean
        get() = prefs.getBoolean("prayer_reminders_enabled", true)
        set(value) = prefs.edit().putBoolean("prayer_reminders_enabled", value).apply()

    var adhkarRemindersEnabled: Boolean
        get() = prefs.getBoolean("adhkar_reminders_enabled", true)
        set(value) = prefs.edit().putBoolean("adhkar_reminders_enabled", value).apply()

    var dailyVerseReminderEnabled: Boolean
        get() = prefs.getBoolean("daily_verse_reminder_enabled", true)
        set(value) = prefs.edit().putBoolean("daily_verse_reminder_enabled", value).apply()

    var quietHoursEnabled: Boolean
        get() = prefs.getBoolean("quiet_hours_enabled", false)
        set(value) = prefs.edit().putBoolean("quiet_hours_enabled", value).apply()

    var defaultReadingMode: String
        get() = prefs.getString("default_reading_mode", "CONTINUOUS") ?: "CONTINUOUS"
        set(value) = prefs.edit().putString("default_reading_mode", value).apply()
}
