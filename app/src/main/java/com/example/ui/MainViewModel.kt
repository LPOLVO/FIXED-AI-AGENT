package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ClipAudioItem
import com.example.audio.ClipAudioScope
import com.example.audio.GeminiArabicSpeechPlayer
import com.example.audio.IslamicClipPlayer
import com.example.audio.QuranAudioPlayer
import com.example.data.ai.AiChatMessage
import com.example.data.ai.AiStreamEvent
import com.example.data.ai.GeminiIslamicAiRepository
import com.example.data.ai.IslamicAiRepository
import com.example.data.model.Ayah
import com.example.data.model.DhikrItem
import com.example.data.model.HadithBookmark
import com.example.data.model.HadithCollection
import com.example.data.model.HadithItem
import com.example.data.model.HadithSection
import com.example.data.model.IslamicCalendarDay
import com.example.data.model.NameOfAllah
import com.example.data.model.PrayerSchedule
import com.example.data.model.QuranBookmark
import com.example.data.model.SurahMeta
import com.example.data.model.SurahReadingMode
import com.example.data.repository.AdhkarRepository
import com.example.data.repository.HadithRepository
import com.example.data.repository.NamesRepository
import com.example.data.repository.OnboardingPreferences
import com.example.data.repository.PrayerTimeCalculator
import com.example.data.repository.QuranRepository
import com.example.data.repository.UserPreferencesRepository
import com.example.sensor.CompassSensorManager
import com.example.ui.navigation.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val quranRepo = QuranRepository(application)
    val adhkarRepo = AdhkarRepository(application)
    val namesRepo = NamesRepository(application)
    val hadithRepo = HadithRepository(application)
    val prayerCalculator = PrayerTimeCalculator()
    val prefs = UserPreferencesRepository(application)
    val onboardingPrefs = OnboardingPreferences(application)
    val downloadManager = com.example.data.download.QuranDownloadManager(application, quranRepo)
    val audioPlayer = QuranAudioPlayer(application, downloadManager, quranRepo, prefs)
    val clipPlayer = IslamicClipPlayer()
    val aiSpeechPlayer = GeminiArabicSpeechPlayer(application)
    val compassSensor = CompassSensorManager(application)

    // Persistent First-Launch Onboarding State (null while initial DataStore emission loads)
    val hasCompletedOnboarding: StateFlow<Boolean?> = onboardingPrefs.hasCompletedOnboardingFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val isReplayingOnboarding = MutableStateFlow(false)

    fun completeOnboarding() {
        isReplayingOnboarding.value = false
        viewModelScope.launch {
            onboardingPrefs.setHasCompletedOnboarding(true)
        }
    }

    fun replayOnboardingFromSettings() {
        // Only toggles transient replay overlay; does NOT reset DataStore or delete any user data
        isReplayingOnboarding.value = true
    }

    fun dismissReplayedOnboarding() {
        isReplayingOnboarding.value = false
    }

    // Download and Storage State (loaded off the Main Thread to avoid startup frame drops)
    val storageInfo = MutableStateFlow(com.example.data.model.StorageUsageInfo(0L, 0L))
    val autoDownloadOnListen = MutableStateFlow(prefs.autoDownloadOnListen)
    val multiReciterStates = downloadManager.multiReciterStates
    val downloadedReciterCounts = downloadManager.downloadedReciterCounts
    val downloadedRecitersPerSurah = downloadManager.downloadedRecitersPerSurah
    val downloadedSurahsSummary = MutableStateFlow<List<com.example.data.model.DownloadedSurahSummary>>(emptyList())

    // Settings States
    val autoPlayNextSurah = MutableStateFlow(prefs.autoPlayNextSurah)
    val prayerReminders = MutableStateFlow(prefs.prayerRemindersEnabled)
    val adhkarReminders = MutableStateFlow(prefs.adhkarRemindersEnabled)
    val dailyVerseReminder = MutableStateFlow(prefs.dailyVerseReminderEnabled)
    val quietHours = MutableStateFlow(prefs.quietHoursEnabled)

    fun refreshStorageInfo() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            storageInfo.value = downloadManager.getStorageUsage()
            downloadedSurahsSummary.value = downloadManager.getAllDownloadedSurahsSummary()
        }
    }

    fun setAutoDownloadOnListen(enabled: Boolean) {
        prefs.autoDownloadOnListen = enabled
        autoDownloadOnListen.value = enabled
    }

    fun setAutoPlayNextSurah(enabled: Boolean) {
        prefs.autoPlayNextSurah = enabled
        autoPlayNextSurah.value = enabled
    }

    fun setPrayerReminders(enabled: Boolean) {
        prefs.prayerRemindersEnabled = enabled
        prayerReminders.value = enabled
    }

    fun setAdhkarReminders(enabled: Boolean) {
        prefs.adhkarRemindersEnabled = enabled
        adhkarReminders.value = enabled
    }

    fun setDailyVerseReminder(enabled: Boolean) {
        prefs.dailyVerseReminderEnabled = enabled
        dailyVerseReminder.value = enabled
    }

    fun setQuietHours(enabled: Boolean) {
        prefs.quietHoursEnabled = enabled
        quietHours.value = enabled
    }

    fun downloadSurah(surahId: Int) {
        downloadManager.downloadSurah(surahId, prefs.selectedReciterId)
        refreshStorageInfo()
    }

    fun downloadSurahWithReciter(surahId: Int, reciterId: String) {
        downloadManager.downloadSurah(surahId, reciterId)
        refreshStorageInfo()
    }

    fun downloadSurahAllReciters(surahId: Int) {
        downloadManager.downloadSurahAllReciters(surahId)
        refreshStorageInfo()
    }

    fun cancelSurahDownload(surahId: Int) {
        downloadManager.cancelDownload(surahId, prefs.selectedReciterId)
        refreshStorageInfo()
    }

    fun cancelSurahAllRecitersDownload(surahId: Int) {
        downloadManager.cancelSurahAllRecitersDownload(surahId)
        refreshStorageInfo()
    }

    fun deleteSurahDownload(surahId: Int) {
        downloadManager.deleteSurahDownload(surahId, prefs.selectedReciterId)
        refreshStorageInfo()
    }

    fun deleteSurahReciter(surahId: Int, reciterId: String) {
        downloadManager.deleteSurahDownload(surahId, reciterId)
        refreshStorageInfo()
    }

    fun deleteSurahAllReciters(surahId: Int) {
        downloadManager.deleteSurahAllReciters(surahId)
        refreshStorageInfo()
    }

    fun downloadCompleteQuran() {
        downloadManager.downloadAllSurahs(prefs.selectedReciterId)
        refreshStorageInfo()
    }

    fun cancelAllDownloads() {
        downloadManager.cancelAllDownloads()
        refreshStorageInfo()
    }

    fun deleteAllDownloads() {
        downloadManager.deleteAllDownloads()
        refreshStorageInfo()
    }

    // Navigation BackStack
    private val _screenStack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val screenStack: StateFlow<List<Screen>> = _screenStack.asStateFlow()
    val currentScreen: Screen get() = _screenStack.value.lastOrNull() ?: Screen.Home

    fun navigateTo(screen: Screen) {
        val current = _screenStack.value
        // If navigating to home, reset stack
        if (screen is Screen.Home) {
            _screenStack.value = listOf(Screen.Home)
        } else {
            _screenStack.value = current + screen
        }
    }

    fun navigateBack(): Boolean {
        val current = _screenStack.value
        if (current.size > 1) {
            _screenStack.value = current.dropLast(1)
            return true
        }
        return false
    }

    // Home & Prayer State
    val prayerSchedule = MutableStateFlow<PrayerSchedule?>(null)
    val isPrayerLoading = MutableStateFlow(false)
    val prayerErrorMessage = MutableStateFlow<String?>(null)
    val hijriDate = MutableStateFlow<IslamicCalendarDay?>(null)
    val dailyVerse = MutableStateFlow<Pair<SurahMeta, Ayah>?>(null)
    val lastRead = MutableStateFlow<Triple<Int, String, Int>?>(null)

    // Quran State
    val surahsList = MutableStateFlow<List<SurahMeta>>(emptyList())
    val surahSearchQuery = MutableStateFlow("")
    val filteredSurahs = MutableStateFlow<List<SurahMeta>>(emptyList())
    val currentReaderSurah = MutableStateFlow<SurahMeta?>(null)
    val currentAyahs = MutableStateFlow<List<Ayah>>(emptyList())
    val isAyahsLoading = MutableStateFlow(false)
    val readerErrorMessage = MutableStateFlow<String?>(null)
    val bookmarks = MutableStateFlow<List<QuranBookmark>>(emptyList())
    val quranFontSize = MutableStateFlow(prefs.quranFontSize)
    val activeReadingMode = MutableStateFlow(
        if (prefs.defaultReadingMode == SurahReadingMode.VERSE_BY_VERSE.name) {
            SurahReadingMode.VERSE_BY_VERSE
        } else {
            SurahReadingMode.CONTINUOUS
        }
    )

    // Adhkar State (immutable copies + per-ID counts cache)
    val selectedAdhkarCategory = MutableStateFlow("morning")
    val adhkarList = MutableStateFlow<List<DhikrItem>>(emptyList())
    private val adhkarCountsCache = mutableMapOf<Int, Int>()
    val tasbihCount = MutableStateFlow(0)
    val tasbihTarget = MutableStateFlow(33)
    val tasbihTotalLifetime = MutableStateFlow(prefs.tasbihLifetimeCount)

    // Names of Allah State
    val namesList = MutableStateFlow<List<NameOfAllah>>(emptyList())
    val namesSearchQuery = MutableStateFlow("")

    // Hadith State
    val hadithCollections = MutableStateFlow<List<HadithCollection>>(emptyList())
    val currentHadithSections = MutableStateFlow<List<HadithSection>>(emptyList())
    val currentHadiths = MutableStateFlow<List<HadithItem>>(emptyList())
    val hadithBookmarks = MutableStateFlow<List<HadithBookmark>>(emptyList())
    val isHadithsLoading = MutableStateFlow(false)

    // Qibla State
    val qiblaAngle = MutableStateFlow(0.0)

    // Islamic AI Assistant State
    private val aiRepository: IslamicAiRepository = GeminiIslamicAiRepository()
    val aiMessages = MutableStateFlow<List<AiChatMessage>>(
        listOf(
            AiChatMessage(
                id = 1L,
                isUser = false,
                text = "السلام عليكم ورحمة الله وبركاته! أنا المساعد الإسلامي الذكي في تطبيق نور القرآن.\nيمكنك سؤالي عن أي آية أو سورة في القرآن الكريم، الأحاديث النبوية، مواقيت الصلاة في مدينتك، الأذكار، أو التاريخ الهجري."
            )
        )
    )
    val isAiLoading = MutableStateFlow(false)
    val streamingMessageId = MutableStateFlow<Long?>(null)
    val streamingMessageText = MutableStateFlow("")
    private var activeAiJob: kotlinx.coroutines.Job? = null

    init {
        audioPlayer.onBeforeStartPlayback = {
            clipPlayer.stop()
            aiSpeechPlayer.stop()
        }
        clipPlayer.onBeforePlay = {
            audioPlayer.stop()
            aiSpeechPlayer.stop()
        }
        aiSpeechPlayer.onBeforeSpeak = {
            audioPlayer.stop()
            clipPlayer.stop()
        }
        loadInitialData()
        refreshStorageInfo()
        startPrayerCountdownTicker()
    }

    private fun startPrayerCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                recomputeCurrentScheduleCountdown()
            }
        }
    }

    private fun loadInitialData() {
        surahsList.value = quranRepo.allSurahs
        filteredSurahs.value = quranRepo.allSurahs
        dailyVerse.value = quranRepo.getDailyVerse()
        bookmarks.value = prefs.getBookmarks()
        lastRead.value = prefs.getLastRead()

        // Adhkar
        loadAdhkar()

        // Names
        namesList.value = namesRepo.getNames()

        // Hadith
        hadithCollections.value = hadithRepo.collections
        hadithBookmarks.value = prefs.getHadithBookmarks()

        // Prayer times & Hijri date
        refreshPrayerAndDate()

        // Auto-play next Surah in sequence
        audioPlayer.onSurahCompleted = { nextSurahId, mode ->
            openSurahReader(nextSurahId, initialAyah = 1, mode = mode)
            val reciterId = prefs.selectedReciterId
            if (mode == SurahReadingMode.CONTINUOUS) {
                audioPlayer.playFullSurah(nextSurahId, reciterId)
            } else {
                viewModelScope.launch {
                    val versesResult = quranRepo.getSurahVerses(nextSurahId, reciterId)
                    versesResult.onSuccess { list ->
                        if (list.isNotEmpty()) {
                            audioPlayer.playAyah(list.first(), nextSurahId, list, reciterId)
                        }
                    }
                }
            }
        }

        audioPlayer.onNavigateSurah = { targetSurahId, mode ->
            openSurahReader(targetSurahId, initialAyah = 1, mode = mode)
            val reciterId = prefs.selectedReciterId
            if (mode == SurahReadingMode.CONTINUOUS) {
                audioPlayer.playFullSurah(targetSurahId, reciterId)
            }
        }
    }

    fun refreshPrayerAndDate() {
        val lat = prefs.latitude
        val lng = prefs.longitude
        val city = prefs.prayerCityName
        val countryAr = prefs.prayerCountryNameAr
        val tzId = prefs.prayerTimeZoneId
        val methodId = prefs.prayerCalcMethod
        val tz = TimeZone.getTimeZone(tzId)
        val now = Calendar.getInstance(tz)

        hijriDate.value = prayerCalculator.getHijriCalendarDay(now)
        val qibla = prayerCalculator.calculateQibla(lat, lng)
        qiblaAngle.value = qibla
        compassSensor.updateQiblaBearing(qibla.toFloat())

        // Use today's cached online verified times if present for current city/country
        val cached = loadCachedOnlinePrayerSchedule()
        if (cached != null) {
            prayerSchedule.value = cached
        } else {
            prayerSchedule.value = prayerCalculator.calculatePrayerTimes(
                latitude = lat,
                longitude = lng,
                calendar = now,
                cityName = city,
                countryName = countryAr,
                timeZoneId = tzId,
                methodId = methodId
            )
            refreshPrayerScheduleOnline()
        }
    }

    private fun recomputeCurrentScheduleCountdown() {
        val current = prayerSchedule.value ?: return
        if (current.isOnlineVerified) {
            prayerSchedule.value = prayerCalculator.buildScheduleFromTimes(
                fajr = current.fajr,
                sunrise = current.sunrise,
                dhuhr = current.dhuhr,
                asr = current.asr,
                maghrib = current.maghrib,
                isha = current.isha,
                cityName = current.cityName,
                countryName = current.countryName,
                timeZoneId = current.timeZoneId,
                isOnlineVerified = true
            )
        } else {
            prayerSchedule.value = prayerCalculator.calculatePrayerTimes(
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                cityName = prefs.prayerCityName,
                countryName = prefs.prayerCountryNameAr,
                timeZoneId = prefs.prayerTimeZoneId,
                methodId = prefs.prayerCalcMethod
            )
        }
    }

    fun refreshPrayerScheduleOnline() {
        val cityEn = prefs.prayerCityNameEn
        val countryEn = prefs.prayerCountryNameEn
        val cityAr = prefs.prayerCityName
        val countryAr = prefs.prayerCountryNameAr
        val methodId = prefs.prayerCalcMethod
        val tzId = prefs.prayerTimeZoneId

        viewModelScope.launch {
            isPrayerLoading.value = true
            prayerErrorMessage.value = null
            val result = prayerCalculator.fetchOnlinePrayerTimes(
                cityEn = cityEn,
                countryEn = countryEn,
                cityAr = cityAr,
                countryAr = countryAr,
                methodId = methodId,
                fallbackTimeZoneId = tzId
            )
            result.onSuccess { (schedule, lat, lng) ->
                prefs.latitude = lat
                prefs.longitude = lng
                prefs.prayerTimeZoneId = schedule.timeZoneId
                saveCachedOnlinePrayerSchedule(schedule)
                prayerSchedule.value = schedule
                val qibla = prayerCalculator.calculateQibla(lat, lng)
                qiblaAngle.value = qibla
                compassSensor.updateQiblaBearing(qibla.toFloat())
                isPrayerLoading.value = false
            }.onFailure { err ->
                prayerErrorMessage.value = err.message
                isPrayerLoading.value = false
            }
        }
    }

    private fun todayCacheKey(): String {
        val tz = TimeZone.getTimeZone(prefs.prayerTimeZoneId)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        return "${fmt.format(Date())}|${prefs.prayerCountryNameEn}|${prefs.prayerCityNameEn}|${prefs.prayerCalcMethod}"
    }

    private fun saveCachedOnlinePrayerSchedule(schedule: PrayerSchedule) {
        try {
            val obj = JSONObject().apply {
                put("fajr", schedule.fajr)
                put("sunrise", schedule.sunrise)
                put("dhuhr", schedule.dhuhr)
                put("asr", schedule.asr)
                put("maghrib", schedule.maghrib)
                put("isha", schedule.isha)
                put("cityName", schedule.cityName)
                put("countryName", schedule.countryName)
                put("timeZoneId", schedule.timeZoneId)
            }
            prefs.prayerScheduleCacheDate = todayCacheKey()
            prefs.prayerScheduleCacheJson = obj.toString()
        } catch (_: Exception) {}
    }

    private fun loadCachedOnlinePrayerSchedule(): PrayerSchedule? {
        if (prefs.prayerScheduleCacheDate != todayCacheKey()) return null
        val raw = prefs.prayerScheduleCacheJson
        if (raw.isBlank()) return null
        return try {
            val obj = JSONObject(raw)
            prayerCalculator.buildScheduleFromTimes(
                fajr = obj.getString("fajr"),
                sunrise = obj.getString("sunrise"),
                dhuhr = obj.getString("dhuhr"),
                asr = obj.getString("asr"),
                maghrib = obj.getString("maghrib"),
                isha = obj.getString("isha"),
                cityName = obj.optString("cityName", prefs.prayerCityName),
                countryName = obj.optString("countryName", prefs.prayerCountryNameAr),
                timeZoneId = obj.optString("timeZoneId", prefs.prayerTimeZoneId),
                isOnlineVerified = true
            )
        } catch (_: Exception) {
            null
        }
    }

    // Quran Actions
    fun filterSurahs(query: String) {
        surahSearchQuery.value = query
        filteredSurahs.value = quranRepo.searchSurahs(query)
    }

    fun setReadingMode(mode: SurahReadingMode, switchPlayingAudio: Boolean = false) {
        activeReadingMode.value = mode
        prefs.defaultReadingMode = mode.name
        if (switchPlayingAudio) {
            val surah = currentReaderSurah.value ?: return
            val reciterId = prefs.selectedReciterId
            val isCurrentlyActive = audioPlayer.audioState.value.isPlaying || audioPlayer.audioState.value.isLoading
            if (isCurrentlyActive) {
                if (mode == SurahReadingMode.CONTINUOUS) {
                    audioPlayer.playFullSurah(surah.id, reciterId)
                } else {
                    val verses = currentAyahs.value
                    if (verses.isNotEmpty()) {
                        audioPlayer.playAyah(verses.first(), surah.id, verses, reciterId)
                    }
                }
            }
        }
    }

    fun openSurahReader(
        surahId: Int,
        initialAyah: Int = 1,
        mode: SurahReadingMode? = null,
        autoPlayAudio: Boolean = false
    ) {
        val meta = quranRepo.getSurahMeta(surahId) ?: return
        if (mode != null) {
            activeReadingMode.value = mode
            prefs.defaultReadingMode = mode.name
        }
        val effectiveMode = mode ?: activeReadingMode.value
        currentReaderSurah.value = meta
        prefs.saveLastRead(meta.id, meta.name, initialAyah)
        lastRead.value = Triple(meta.id, meta.name, initialAyah)

        navigateTo(Screen.QuranReader(surahId))
        loadSurahAyahs(surahId)

        if (autoPlayAudio) {
            val reciterId = prefs.selectedReciterId
            if (effectiveMode == SurahReadingMode.CONTINUOUS) {
                audioPlayer.playFullSurah(surahId, reciterId)
            } else {
                viewModelScope.launch {
                    val versesResult = quranRepo.getSurahVerses(surahId, reciterId, prefs.selectedTranslationId)
                    versesResult.onSuccess { list ->
                        val startAyah = list.find { it.numberInSurah == initialAyah } ?: list.firstOrNull()
                        if (startAyah != null) {
                            audioPlayer.playAyah(startAyah, surahId, list, reciterId)
                        }
                    }
                }
            }
        }
    }

    fun loadSurahAyahs(surahId: Int) {
        viewModelScope.launch {
            isAyahsLoading.value = true
            readerErrorMessage.value = null
            val reciterId = prefs.selectedReciterId
            val translationId = prefs.selectedTranslationId

            val result = quranRepo.getSurahVerses(surahId, reciterId, translationId)
            result.onSuccess { ayahs ->
                currentAyahs.value = ayahs.map {
                    it.copy(isBookmarked = prefs.isBookmarked(surahId, it.numberInSurah))
                }
                isAyahsLoading.value = false
            }.onFailure { err ->
                readerErrorMessage.value = err.message ?: "حدث خطأ أثناء تحميل السورة"
                isAyahsLoading.value = false
            }
        }
    }

    fun toggleBookmark(surahId: Int, surahName: String, ayahNumber: Int, ayahText: String) {
        if (prefs.isBookmarked(surahId, ayahNumber)) {
            prefs.removeBookmark(surahId, ayahNumber)
        } else {
            prefs.addBookmark(QuranBookmark(surahId, surahName, ayahNumber, ayahText))
        }
        bookmarks.value = prefs.getBookmarks()
        currentAyahs.value = currentAyahs.value.map {
            if (it.numberInSurah == ayahNumber) it.copy(isBookmarked = !it.isBookmarked) else it
        }
    }

    fun updateFontSize(newSize: Float) {
        quranFontSize.value = newSize
        prefs.quranFontSize = newSize
    }

    // Adhkar Actions
    fun selectAdhkarCategory(category: String) {
        selectedAdhkarCategory.value = category
        loadAdhkar()
    }

    private fun loadAdhkar() {
        val baseList = adhkarRepo.getByCategory(selectedAdhkarCategory.value)
        adhkarList.value = baseList.map { item ->
            val saved = adhkarCountsCache[item.id] ?: 0
            item.copy(currentCount = saved.coerceIn(0, item.repetitions))
        }
    }

    fun incrementDhikrCount(item: DhikrItem) {
        var didIncrement = false
        val newList = adhkarList.value.map { existing ->
            if (existing.id == item.id && existing.currentCount < existing.repetitions) {
                didIncrement = true
                val nextCount = existing.currentCount + 1
                adhkarCountsCache[existing.id] = nextCount
                existing.copy(currentCount = nextCount)
            } else {
                existing
            }
        }
        if (didIncrement) {
            adhkarList.value = newList
            prefs.tasbihLifetimeCount += 1
            tasbihTotalLifetime.value = prefs.tasbihLifetimeCount
        }
    }

    fun resetDhikrCount(item: DhikrItem) {
        adhkarCountsCache[item.id] = 0
        adhkarList.value = adhkarList.value.map { existing ->
            if (existing.id == item.id) existing.copy(currentCount = 0) else existing
        }
    }

    // Digital Tasbih
    fun tapTasbih() {
        tasbihCount.value += 1
        prefs.tasbihLifetimeCount += 1
        tasbihTotalLifetime.value = prefs.tasbihLifetimeCount
    }

    fun resetTasbih() {
        tasbihCount.value = 0
    }

    // Names of Allah Actions
    fun searchNames(query: String) {
        namesSearchQuery.value = query
        namesList.value = namesRepo.searchNames(query)
    }

    // Hadith Actions
    fun openHadithCollection(collectionId: String, collectionName: String) {
        navigateTo(Screen.HadithSections(collectionId, collectionName))
        viewModelScope.launch {
            isHadithsLoading.value = true
            currentHadithSections.value = hadithRepo.getSections(collectionId)
            isHadithsLoading.value = false
        }
    }

    fun openHadithReader(collectionId: String, sectionId: String, sectionName: String) {
        navigateTo(Screen.HadithReader(collectionId, sectionId, sectionName))
        viewModelScope.launch {
            isHadithsLoading.value = true
            currentHadiths.value = hadithRepo.getHadiths(collectionId, sectionId)
            isHadithsLoading.value = false
        }
    }

    fun toggleHadithBookmark(
        collectionId: String,
        sectionId: String,
        sectionName: String,
        hadith: HadithItem
    ) {
        hadithBookmarks.value = prefs.toggleHadithBookmark(
            HadithBookmark(
                collectionId = collectionId,
                sectionId = sectionId,
                sectionName = sectionName,
                hadithNumber = hadith.hadithNumber,
                text = hadith.text,
                grade = hadith.grade
            )
        )
    }

    // Country -> City Selector
    fun selectCountryAndCity(
        country: PrayerTimeCalculator.CountryOption,
        city: PrayerTimeCalculator.CityCoordinate
    ) {
        prefs.prayerCountryNameAr = country.nameAr
        prefs.prayerCountryNameEn = country.nameEn
        prefs.prayerCityName = city.nameAr
        prefs.prayerCityNameEn = city.nameEn
        prefs.prayerCalcMethod = country.methodId
        prefs.prayerTimeZoneId = city.timeZoneId
        prefs.latitude = city.latitude
        prefs.longitude = city.longitude
        prefs.prayerScheduleCacheDate = ""
        prefs.prayerScheduleCacheJson = ""
        refreshPrayerAndDate()
    }

    fun selectCustomCountryAndCity(
        country: PrayerTimeCalculator.CountryOption,
        customCityName: String
    ) {
        val cleanCity = customCityName.trim()
        if (cleanCity.isEmpty()) return
        prefs.prayerCountryNameAr = country.nameAr
        prefs.prayerCountryNameEn = country.nameEn
        prefs.prayerCityName = cleanCity
        prefs.prayerCityNameEn = cleanCity
        prefs.prayerCalcMethod = country.methodId
        prefs.prayerTimeZoneId = country.defaultTimeZoneId
        prefs.prayerScheduleCacheDate = ""
        prefs.prayerScheduleCacheJson = ""
        refreshPrayerScheduleOnline()
    }

    fun selectCity(city: PrayerTimeCalculator.CityCoordinate) {
        val country = prayerCalculator.countries.find { c ->
            c.cities.any { it.nameEn == city.nameEn }
        }
        if (country != null) {
            selectCountryAndCity(country, city)
        } else {
            prefs.prayerCityName = city.nameAr
            prefs.prayerCityNameEn = city.nameEn
            prefs.prayerTimeZoneId = city.timeZoneId
            prefs.latitude = city.latitude
            prefs.longitude = city.longitude
            refreshPrayerAndDate()
        }
    }

    // Authentic Human Clip Audio Actions (Adhkar, Nawawi 40, 99 Names)
    fun playDhikrSingle(item: DhikrItem) {
        val url = item.audioUrl ?: return
        val label = item.title.ifBlank { item.arabic.take(40) }
        clipPlayer.playSingle(
            scope = ClipAudioScope.ADHKAR,
            item = ClipAudioItem(
                id = "dhikr_${item.id}",
                title = label,
                subtitle = item.reciterName,
                audioUrl = url
            )
        )
    }

    fun playAdhkarSequentially(startIndex: Int = 0) {
        val playable = adhkarList.value.mapNotNull { item ->
            val url = item.audioUrl ?: return@mapNotNull null
            val label = item.title.ifBlank { item.arabic.take(40) }
            ClipAudioItem(
                id = "dhikr_${item.id}",
                title = label,
                subtitle = item.reciterName,
                audioUrl = url
            )
        }
        if (playable.isNotEmpty()) {
            clipPlayer.playQueue(ClipAudioScope.ADHKAR, playable, startIndex)
        }
    }

    fun playHadithSingle(item: HadithItem, collectionId: String) {
        if (collectionId != "ara-nawawi") return
        val url = item.audioUrl ?: return
        val title = if (item.title.isNotBlank()) {
            "الحديث ${item.hadithNumber}: ${item.title}"
        } else {
            "الحديث رقم ${item.hadithNumber}"
        }
        clipPlayer.playSingle(
            scope = ClipAudioScope.HADITH_NAWAWI,
            item = ClipAudioItem(
                id = "hadith_nawawi_${item.hadithNumber}",
                title = title,
                subtitle = "الشيخ أحمد النفيس",
                audioUrl = url
            )
        )
    }

    fun playNawawiSequentially(startIndex: Int = 0) {
        val playable = currentHadiths.value.mapNotNull { item ->
            val url = item.audioUrl ?: return@mapNotNull null
            val title = if (item.title.isNotBlank()) {
                "الحديث ${item.hadithNumber}: ${item.title}"
            } else {
                "الحديث رقم ${item.hadithNumber}"
            }
            ClipAudioItem(
                id = "hadith_nawawi_${item.hadithNumber}",
                title = title,
                subtitle = "الشيخ أحمد النفيس",
                audioUrl = url
            )
        }
        if (playable.isNotEmpty()) {
            clipPlayer.playQueue(ClipAudioScope.HADITH_NAWAWI, playable, startIndex)
        }
    }

    fun playNameSingle(item: NameOfAllah) {
        val url = item.audioUrl ?: return
        clipPlayer.playSingle(
            scope = ClipAudioScope.NAMES,
            item = ClipAudioItem(
                id = "name_${item.number}",
                title = item.arabic,
                subtitle = item.transliteration,
                audioUrl = url
            )
        )
    }

    fun playNamesSequentially(startIndex: Int = 0) {
        val playable = namesList.value.mapNotNull { item ->
            val url = item.audioUrl ?: return@mapNotNull null
            ClipAudioItem(
                id = "name_${item.number}",
                title = item.arabic,
                subtitle = item.transliteration,
                audioUrl = url
            )
        }
        if (playable.isNotEmpty()) {
            clipPlayer.playQueue(ClipAudioScope.NAMES, playable, startIndex)
        }
    }

    // Islamic AI Assistant Actions (SSE Streaming + Smooth Cluster-Safe Progressive Reveal)
    fun stopAiGeneration() {
        val currentId = streamingMessageId.value
        val partial = streamingMessageText.value.trim()
        activeAiJob?.cancel()
        activeAiJob = null
        if (currentId != null && partial.isNotEmpty()) {
            commitAssistantMessage(currentId, partial)
        }
        isAiLoading.value = false
        streamingMessageId.value = null
        streamingMessageText.value = ""
    }

    private fun commitAssistantMessage(
        assistantMsgId: Long,
        finalText: String,
        isError: Boolean = false
    ) {
        val list = aiMessages.value
        if (list.isNotEmpty() && list.last().id == assistantMsgId) {
            val updated = list.toMutableList()
            updated[updated.lastIndex] = updated.last().copy(text = finalText, isError = isError)
            aiMessages.value = updated
        } else {
            aiMessages.value = list.map { msg ->
                if (msg.id == assistantMsgId) msg.copy(text = finalText, isError = isError) else msg
            }
        }
    }

    fun retryLastAiQuestion(onCompletedText: ((String) -> Unit)? = null) {
        if (isAiLoading.value) return
        val current = aiMessages.value
        val lastUserMsg = current.lastOrNull { it.isUser } ?: return
        val cleaned = if (current.lastOrNull()?.isError == true) {
            current.dropLast(1)
        } else {
            current
        }
        // Remove duplicated trailing user message before resending
        val withoutLastUser = if (cleaned.lastOrNull()?.id == lastUserMsg.id) {
            cleaned.dropLast(1)
        } else {
            cleaned
        }
        aiMessages.value = withoutLastUser
        sendAiQuestion(lastUserMsg.text, onCompletedText)
    }

    private fun advanceIndexSafely(text: String, startIndex: Int, steps: Int): Int {
        var idx = startIndex
        var count = 0
        while (idx < text.length && count < steps) {
            idx++
            // Keep UTF-16 surrogate pairs together
            if (idx < text.length && Character.isLowSurrogate(text[idx])) {
                idx++
            }
            // Keep Arabic Tashkeel / combining diacritics glued to their base letter
            while (idx < text.length && isArabicCombiningMark(text[idx])) {
                idx++
            }
            count++
        }
        return idx.coerceAtMost(text.length)
    }

    private fun isArabicCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return code in 0x064B..0x065F ||
            code == 0x0670 ||
            code in 0x06D6..0x06ED
    }

    fun sendAiQuestion(question: String, onCompletedText: ((String) -> Unit)? = null) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || isAiLoading.value) return

        aiSpeechPlayer.stop()
        val previousHistory = aiMessages.value
        val nowTs = System.currentTimeMillis()
        val userMsg = AiChatMessage(
            id = nowTs,
            isUser = true,
            text = trimmed
        )
        val assistantMsgId = nowTs + 1L
        val placeholderReply = AiChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = ""
        )
        aiMessages.value = previousHistory + userMsg + placeholderReply

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            isAiLoading.value = true
            streamingMessageText.value = ""
            streamingMessageId.value = assistantMsgId

            val fullBuffer = StringBuilder()
            var streamFinished = false
            var streamError: String? = null

            val collectorJob = launch {
                aiRepository.streamQuestion(
                    question = trimmed,
                    history = previousHistory,
                    prayerSchedule = prayerSchedule.value,
                    hijriDate = hijriDate.value,
                    quranRepo = quranRepo
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Chunk -> {
                            synchronized(fullBuffer) {
                                fullBuffer.append(event.delta)
                            }
                        }
                        is AiStreamEvent.Done -> {
                            synchronized(fullBuffer) {
                                if (fullBuffer.isEmpty() && event.fullText.isNotBlank()) {
                                    fullBuffer.append(event.fullText)
                                }
                            }
                            streamFinished = true
                        }
                        is AiStreamEvent.Error -> {
                            streamError = event.message
                            streamFinished = true
                        }
                    }
                }
                streamFinished = true
            }

            var shownLength = 0
            while (isActive) {
                val snapshot = synchronized(fullBuffer) { fullBuffer.toString() }
                val remaining = snapshot.length - shownLength

                if (remaining > 0) {
                    // Ultra-snappy sequential reveal: smooth Arabic streaming with zero artificial lag
                    val steps = if (!streamFinished) {
                        when {
                            remaining > 80 -> 14
                            remaining > 24 -> 7
                            else -> 4
                        }
                    } else {
                        when {
                            remaining > 80 -> 20
                            remaining > 24 -> 10
                            else -> 5
                        }
                    }
                    shownLength = advanceIndexSafely(snapshot, shownLength, steps)
                    streamingMessageText.value = snapshot.substring(0, shownLength)
                    delay(if (streamFinished) 8L else 10L)
                } else if (streamFinished) {
                    val hasRealAnswer = snapshot.isNotBlank()
                    val finalText = when {
                        hasRealAnswer -> snapshot.trim()
                        !streamError.isNullOrBlank() -> streamError!!
                        else -> "لم يصل رد نصي من النموذج، يرجى المحاولة مرة أخرى."
                    }
                    commitAssistantMessage(
                        assistantMsgId = assistantMsgId,
                        finalText = finalText,
                        isError = !hasRealAnswer
                    )
                    isAiLoading.value = false
                    streamingMessageId.value = null
                    streamingMessageText.value = ""
                    if (hasRealAnswer) {
                        onCompletedText?.invoke(finalText)
                    }
                    break
                } else {
                    delay(32L)
                }
            }
            collectorJob.cancel()
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeAiJob?.cancel()
        audioPlayer.release()
        clipPlayer.release()
        aiSpeechPlayer.release()
        compassSensor.stopListening()
    }
}
