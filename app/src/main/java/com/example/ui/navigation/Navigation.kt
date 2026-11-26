package com.example.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object QuranList : Screen("quran_list")
    data class QuranReader(val surahId: Int) : Screen("quran_reader/$surahId")
    object HadithList : Screen("hadith_list")
    data class HadithSections(val collectionId: String, val collectionName: String) :
        Screen("hadith_sections/$collectionId")
    data class HadithReader(val collectionId: String, val sectionId: String, val sectionName: String) :
        Screen("hadith_reader/$collectionId/$sectionId")
    object PrayerTimes : Screen("prayer_times")
    object Qibla : Screen("qibla")
    object Adhkar : Screen("adhkar")
    object Tasbih : Screen("tasbih")
    object NamesOfAllah : Screen("names_of_allah")
    object Calendar : Screen("calendar")
    object Downloads : Screen("downloads")
    object Settings : Screen("settings")
    object IslamicAssistant : Screen("islamic_assistant")
}
