package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class DhikrItem(
    val id: Int,
    val category: String,        // "morning", "evening", "after_prayer", "sleep", "wake", "daily"
    val title: String = "",
    val arabic: String,
    val translation: String,
    val repetitions: Int,
    val currentCount: Int = 0,
    val audioUrl: String? = null,
    val reciterName: String = "الشيخ حمد الدريهم"
)

@Immutable
data class NameOfAllah(
    val number: Int,
    val arabic: String,
    val transliteration: String,
    val meaningEn: String,
    val audioUrl: String? = null,
    val reciterName: String = "تلاوة صوتية"
)

@Immutable
data class HadithCollection(
    val id: String,
    val name: String,
    val nameEn: String,
    val author: String,
    val count: String,
    val reciterName: String? = null
)

@Immutable
data class HadithSection(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val hadithCount: Int? = null,
    val descriptionAr: String = ""
)

@Immutable
data class HadithItem(
    val hadithNumber: String,
    val text: String,
    val englishText: String = "",
    val grade: String = "صحيح",
    val title: String = "",
    val audioUrl: String? = null
)

@Immutable
data class HadithBookmark(
    val collectionId: String,
    val sectionId: String,
    val sectionName: String,
    val hadithNumber: String,
    val text: String,
    val grade: String = "صحيح",
    val timestamp: Long = System.currentTimeMillis()
)

enum class PrayerName(val ar: String, val en: String) {
    FAJR("الفجر", "Fajr"),
    SUNRISE("الشروق", "Sunrise"),
    DHUHR("الظهر", "Dhuhr"),
    ASR("العصر", "Asr"),
    MAGHRIB("المغرب", "Maghrib"),
    ISHA("العشاء", "Isha")
}

@Immutable
data class PrayerSchedule(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val nextPrayer: PrayerName,
    val timeToNext: String,
    val nextPrayerTime: String = "",
    val cityName: String = "مكة المكرمة",
    val countryName: String = "المملكة العربية السعودية",
    val timeZoneId: String = "Asia/Riyadh",
    val isOnlineVerified: Boolean = false
)

@Immutable
data class IslamicCalendarDay(
    val hijriDay: Int,
    val hijriMonthNameAr: String,
    val hijriYear: Int,
    val gregorianDay: Int,
    val gregorianMonthNameAr: String,
    val gregorianYear: Int,
    val dayOfWeekAr: String,
    val islamicEvent: String? = null
)
