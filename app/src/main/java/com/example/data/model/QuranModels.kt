package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class SurahMeta(
    val id: Int,
    val name: String,
    val nameEn: String,
    val meaning: String,
    val verses: Int,
    val type: String // "meccan" or "medinan"
) {
    val isMeccan: Boolean get() = type.equals("meccan", ignoreCase = true)
    val typeAr: String get() = if (isMeccan) "مكية" else "مدنية"
}

@Immutable
data class Ayah(
    val number: Int,             // Global verse index (1..6236)
    val numberInSurah: Int,      // Ayah number inside the surah (1..verses)
    val text: String,            // Uthmani / Arabic text
    val translation: String = "",
    val audioUrl: String = "",
    val isBookmarked: Boolean = false
)

@Immutable
data class JuzInfo(
    val id: Int,
    val nameAr: String,
    val startSurahId: Int,
    val startSurahName: String,
    val startAyah: Int
) {
    val name: String get() = nameAr
}

@Immutable
data class Reciter(
    val id: String,
    val nameAr: String,
    val nameEn: String
) {
    val name: String get() = nameAr
}

@Immutable
data class TranslationOption(
    val id: String,
    val name: String,
    val languageCode: String
)

@Immutable
data class QuranBookmark(
    val surahId: Int,
    val surahName: String,
    val ayahNumber: Int,
    val ayahText: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class SurahReadingMode {
    CONTINUOUS,
    VERSE_BY_VERSE
}
