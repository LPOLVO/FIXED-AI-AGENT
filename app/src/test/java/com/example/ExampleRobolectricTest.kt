package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.AdhkarRepository
import com.example.data.repository.NamesRepository
import com.example.data.repository.PrayerTimeCalculator
import com.example.data.repository.QuranRepository
import com.example.data.repository.UserPreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("نور القرآن", appName)
    }

    @Test
    fun `verify quran repository has 114 surahs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        assertEquals(114, repo.allSurahs.size)
        assertEquals("الفاتحة", repo.allSurahs[0].name)
        assertEquals("الناس", repo.allSurahs[113].name)
    }

    @Test
    fun `verify all 8 reciters are preserved and have correct audio URL bitrates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        assertEquals(8, repo.reciters.size)

        // The four reciters that were previously broken due to hardcoded 128 kbps:
        // 1. Abdul Basit Abdul Samad (Murattal) -> 192 kbps
        val abdulBasitUrl = repo.getReciterAudioUrl("ar.abdulbasitmurattal", 1)
        assertTrue(abdulBasitUrl.contains("/192/ar.abdulbasitmurattal/1.mp3"))

        // 2. Abdullah Basfar -> 192 kbps
        val basfarUrl = repo.getReciterAudioUrl("ar.abdullahbasfar", 1)
        assertTrue(basfarUrl.contains("/192/ar.abdullahbasfar/1.mp3"))

        // 3. Abdul Rahman Al-Sudais -> 192 kbps
        val sudaisUrl = repo.getReciterAudioUrl("ar.abdurrahmaansudais", 1)
        assertTrue(sudaisUrl.contains("/192/ar.abdurrahmaansudais/1.mp3"))

        // 4. Saud Al-Shuraim -> 64 kbps
        val shuraimUrl = repo.getReciterAudioUrl("ar.saoodshuraym", 1)
        assertTrue(shuraimUrl.contains("/64/ar.saoodshuraym/1.mp3"))

        // Other reciters:
        val alafasyUrl = repo.getReciterAudioUrl("ar.alafasy", 1)
        assertTrue(alafasyUrl.contains("/128/ar.alafasy/1.mp3"))
    }

    @Test
    fun `verify user preferences auto play and notifications`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)

        // Verify default auto play next surah is true
        assertTrue(prefs.autoPlayNextSurah)

        prefs.autoPlayNextSurah = false
        assertEquals(false, prefs.autoPlayNextSurah)
        prefs.autoPlayNextSurah = true

        // Verify smart notifications defaults
        assertTrue(prefs.prayerRemindersEnabled)
        assertTrue(prefs.adhkarRemindersEnabled)
        assertTrue(prefs.dailyVerseReminderEnabled)
        assertEquals(false, prefs.quietHoursEnabled)
    }

    @Test
    fun `verify names repository loads 99 names`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = NamesRepository(context)
        val names = repo.getNames()
        assertEquals(99, names.size)
        assertEquals("الرَّحْمَنُ", names[0].arabic)
    }

    @Test
    fun `verify adhkar repository loads items`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AdhkarRepository(context)
        val adhkar = repo.getAdhkar()
        assertTrue(adhkar.isNotEmpty())
    }

    @Test
    fun `verify prayer time calculator calculates qibla for Mecca`() {
        val calc = PrayerTimeCalculator()
        val qibla = calc.calculateQibla(21.4225, 39.8262)
        assertNotNull(qibla)
    }

    @Test
    fun `verify continuous surah audio URLs for all 8 reciters`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)

        val expectedServers = mapOf(
            "ar.alafasy" to "mishary-alafasy/r1",
            "ar.abdulbasitmurattal" to "abdulbasit-abdulsamad/r3",
            "ar.abdullahbasfar" to "abdullah-basfar/r1",
            "ar.hudhaify" to "ali-hudhaifi/r1",
            "ar.husary" to "mahmoud-husary/r1",
            "ar.mahermuaiqly" to "maher-muaiqly/r1",
            "ar.abdurrahmaansudais" to "abdulrahman-sudais/r1",
            "ar.saoodshuraym" to "saud-shuraim/r1"
        )

        repo.reciters.forEach { reciter ->
            val url1 = repo.getContinuousSurahAudioUrl(reciter.id, 1)
            val url36 = repo.getContinuousSurahAudioUrl(reciter.id, 36)
            val url114 = repo.getContinuousSurahAudioUrl(reciter.id, 114)
            val expectedPath = expectedServers[reciter.id]
            assertNotNull("Expected server mapping for ${reciter.id}", expectedPath)
            assertTrue("Expected $expectedPath/001.mp3 in $url1", url1.contains("$expectedPath/001.mp3"))
            assertTrue("Expected $expectedPath/036.mp3 in $url36", url36.contains("$expectedPath/036.mp3"))
            assertTrue("Expected $expectedPath/114.mp3 in $url114", url114.contains("$expectedPath/114.mp3"))
        }
    }

    @Test
    fun `verify reading mode preference defaults to continuous and persists updates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)

        assertEquals("CONTINUOUS", prefs.defaultReadingMode)
        prefs.defaultReadingMode = "VERSE_BY_VERSE"
        assertEquals("VERSE_BY_VERSE", prefs.defaultReadingMode)
        prefs.defaultReadingMode = "CONTINUOUS"
        assertEquals("CONTINUOUS", prefs.defaultReadingMode)
    }

    @Test
    fun `verify mushaf helper strips leading bismillah on non-fatiha non-tawbah surahs and formats arabic numerals`() {
        val ayahBaqarah = com.example.data.model.Ayah(
            number = 8,
            numberInSurah = 1,
            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ الم",
            translation = "Alif, Lam, Meem."
        )
        assertEquals("الم", com.example.ui.screens.cleanAyahTextForMushaf(2, ayahBaqarah))

        val ayahFatiha = com.example.data.model.Ayah(
            number = 1,
            numberInSurah = 1,
            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            translation = "In the name of Allah"
        )
        assertEquals("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", com.example.ui.screens.cleanAyahTextForMushaf(1, ayahFatiha))

        assertEquals("١", com.example.ui.screens.toArabicIndicNumber(1))
        assertEquals("٢٨٦", com.example.ui.screens.toArabicIndicNumber(286))
    }

    @Test
    fun `verify casablanca astronomical prayer calculation puts Asr in afternoon and 10_38 AM next is Dhuhr`() {
        val calc = PrayerTimeCalculator()
        val morocco = calc.countries.first { it.code == "MA" }
        val casablanca = morocco.cities.first { it.nameEn == "Casablanca" }

        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Casablanca")).apply {
            set(2026, java.util.Calendar.NOVEMBER, 12, 10, 38, 0)
        }
        val schedule = calc.calculatePrayerTimes(
            latitude = casablanca.latitude,
            longitude = casablanca.longitude,
            calendar = cal,
            cityName = casablanca.nameAr,
            countryName = morocco.nameAr,
            timeZoneId = casablanca.timeZoneId,
            methodId = morocco.methodId
        )

        val asrHour = schedule.asr.substringBefore(":").toInt()
        assertTrue("Expected Asr hour between 14 and 17 in Casablanca, got ${schedule.asr}", asrHour in 14..17)
        assertEquals(com.example.data.model.PrayerName.DHUHR, schedule.nextPrayer)
        assertEquals("المغرب", schedule.countryName)
    }

    @Test
    fun `verify dhikr item counter increment emits new immutable instance`() {
        val item = com.example.data.model.DhikrItem(
            id = 42,
            category = "morning",
            arabic = "سُبْحَانَ اللَّهِ",
            translation = "Glory be to Allah",
            repetitions = 33,
            currentCount = 0
        )
        val incremented = item.copy(currentCount = item.currentCount + 1)
        assertEquals(0, item.currentCount)
        assertEquals(1, incremented.currentCount)
        assertTrue(item != incremented)
    }

    @Test
    fun `verify gemini islamic AI repository handles unconfigured key and builds low latency payloads`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val quranRepo = QuranRepository(context)
        val unconfiguredRepo = com.example.data.ai.GeminiIslamicAiRepository(apiKeyProvider = { "MY_GEMINI_API_KEY" })

        val missingKeyReply = kotlinx.coroutines.runBlocking {
            unconfiguredRepo.askQuestion(
                question = "ما فضل سورة الكهف؟",
                prayerSchedule = PrayerTimeCalculator().calculatePrayerTimes(21.4225, 39.8262),
                hijriDate = null,
                quranRepo = quranRepo
            )
        }
        assertEquals("gemini-3.5-flash-lite", com.example.data.ai.GeminiIslamicAiRepository.MODEL_CANDIDATES.first())
        assertTrue(com.example.data.ai.GeminiIslamicAiRepository.MODEL_CANDIDATES.contains("gemini-3.8-flash"))
        assertTrue(
            com.example.data.ai.GeminiIslamicAiRepository.MODEL_CANDIDATES.none {
                it.startsWith("gemini-1.") || it.startsWith("gemini-2.")
            }
        )
        assertTrue(missingKeyReply.text.contains("GEMINI_API_KEY"))

        val payload = unconfiguredRepo.buildRequestPayload(
            question = "حدثني عن سورة الكهف",
            history = listOf(
                com.example.data.ai.AiChatMessage(id = 1L, isUser = false, text = "مرحباً"),
                com.example.data.ai.AiChatMessage(id = 2L, isUser = true, text = "ما أركان الإسلام؟"),
                com.example.data.ai.AiChatMessage(id = 3L, isUser = false, text = "أركان الإسلام خمسة"),
                com.example.data.ai.AiChatMessage(id = 4L, isUser = false, text = "تشهد خوادم مؤقتاً", isError = true),
                com.example.data.ai.AiChatMessage(id = 5L, isUser = true, text = "حدثني عن سورة الكهف")
            ),
            prayerSchedule = PrayerTimeCalculator().calculatePrayerTimes(21.4225, 39.8262),
            hijriDate = null,
            quranRepo = quranRepo,
            thinkingLevel = "minimal"
        )
        val systemInstructionText = payload
            .getJSONObject("systemInstruction")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
        assertTrue(systemInstructionText.contains("الكهف"))
        assertEquals(
            "minimal",
            payload.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getString("thinkingLevel")
        )

        val contents = payload.getJSONArray("contents")
        // Initial greeting (id == 1L), error bubbles (isError == true), and duplicate current question excluded -> 2 previous + 1 current = 3
        assertEquals(3, contents.length())

        val sampleGeminiJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "thought": true, "text": "internal reasoning" },
                      { "text": "سورة الكهف من السور المكية العظيمة." }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        assertEquals(
            "سورة الكهف من السور المكية العظيمة.",
            unconfiguredRepo.extractGeneratedText(sampleGeminiJson)
        )
    }

    @Test
    fun `verify segmented playlist prepends basmala at ayah 1 except fatiha tawbah or mid surah`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        val sampleAyahs = listOf(
            com.example.data.model.Ayah(number = 8, numberInSurah = 1, text = "الم", translation = "Alif Lam Meem"),
            com.example.data.model.Ayah(number = 9, numberInSurah = 2, text = "ذَٰلِكَ الْكِتَابُ", translation = "This is the Book")
        )

        // Surah 2 (Al-Baqarah) starting at Ayah 1 -> should prepend Basmala at index 0
        val (baqarahList, baqarahIdx) = com.example.audio.QuranAudioPlayer.buildSegmentedPlaylist(
            surahId = 2,
            startAyahNumber = 1,
            fullSurahAyahs = sampleAyahs,
            quranRepository = repo,
            reciterId = "ar.alafasy"
        )
        assertEquals(3, baqarahList.size)
        assertEquals(0, baqarahIdx)
        assertEquals(com.example.audio.QuranAudioPlayer.BASMALA_AYAH_NUMBER_IN_SURAH, baqarahList[0].numberInSurah)
        assertEquals(1, baqarahList[0].number)

        // Surah 2 starting at Ayah 2 -> should NOT prepend Basmala
        val (midList, midIdx) = com.example.audio.QuranAudioPlayer.buildSegmentedPlaylist(
            surahId = 2,
            startAyahNumber = 2,
            fullSurahAyahs = sampleAyahs,
            quranRepository = repo,
            reciterId = "ar.alafasy"
        )
        assertEquals(2, midList.size)
        assertEquals(1, midIdx)

        // Surah 1 (Al-Fatihah) & Surah 9 (At-Tawbah) starting at Ayah 1 -> should NOT prepend Basmala
        val (fatihaList, fatihaIdx) = com.example.audio.QuranAudioPlayer.buildSegmentedPlaylist(
            surahId = 1,
            startAyahNumber = 1,
            fullSurahAyahs = sampleAyahs,
            quranRepository = repo,
            reciterId = "ar.alafasy"
        )
        assertEquals(2, fatihaList.size)
        assertEquals(0, fatihaIdx)

        val (tawbahList, tawbahIdx) = com.example.audio.QuranAudioPlayer.buildSegmentedPlaylist(
            surahId = 9,
            startAyahNumber = 1,
            fullSurahAyahs = sampleAyahs,
            quranRepository = repo,
            reciterId = "ar.alafasy"
        )
        assertEquals(2, tawbahList.size)
        assertEquals(0, tawbahIdx)
    }

    @Test
    fun `verify wake and daily adhkar categories are non-empty ordered and have real audio urls`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AdhkarRepository(context)

        val wake = repo.getByCategory("wake")
        assertTrue("Expected wake adhkar >= 4", wake.size >= 4)
        assertTrue(wake.all { !it.audioUrl.isNullOrBlank() && it.audioUrl!!.startsWith("https://") })

        val daily = repo.getByCategory("daily")
        assertTrue("Expected daily duas >= 15", daily.size >= 15)
        assertTrue(daily.all { !it.audioUrl.isNullOrBlank() && it.audioUrl!!.startsWith("https://") })

        val afterPrayer = repo.getByCategory("after_prayer")
        val sleep = repo.getByCategory("sleep")
        assertTrue(afterPrayer.isNotEmpty() && afterPrayer.all { !it.audioUrl.isNullOrBlank() })
        assertTrue(sleep.isNotEmpty() && sleep.all { !it.audioUrl.isNullOrBlank() })
    }

    @Test
    fun `verify nawawi hadiths have Sheikh Ahmad Al-Nafees audio while large collections stay text-only`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.HadithRepository(context)

        val nawawiCol = repo.collections.first { it.id == "ara-nawawi" }
        assertEquals("الشيخ أحمد النفيس", nawawiCol.reciterName)
        val bukhariCol = repo.collections.first { it.id == "ara-bukhari" }
        assertEquals(null, bukhariCol.reciterName)

        val nawawiItems = repo.getNawawiHadiths()
        assertEquals(42, nawawiItems.size)
        assertTrue(nawawiItems.all { !it.audioUrl.isNullOrBlank() && it.audioUrl!!.endsWith(".mp3") })
    }

    @Test
    fun `verify all 99 names of Allah have valid audio URLs accurately mapped`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = NamesRepository(context)
        val names = repo.getNames()
        assertEquals(99, names.size)
        assertTrue(names.all { !it.audioUrl.isNullOrBlank() })
        assertTrue(names.first { it.number == 65 }.audioUrl!!.endsWith("/majid.mp3"))
        assertTrue(names.first { it.number == 84 }.audioUrl!!.endsWith("/dhu_l_jalali_wal_ikram.mp3"))
        assertTrue(names.first { it.number == 98 }.audioUrl!!.endsWith("/sabur.mp3"))
        assertTrue(names.first { it.number == 99 }.audioUrl!!.endsWith("/allah.ogg"))
    }

    @Test
    fun `verify gemini system instruction enforces islamic guardrail developer bio and sse chunk parsing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val quranRepo = QuranRepository(context)
        val repo = com.example.data.ai.GeminiIslamicAiRepository(apiKeyProvider = { "TEST_KEY" })

        val payload = repo.buildRequestPayload(
            question = "من صنع التطبيق؟",
            history = emptyList(),
            prayerSchedule = PrayerTimeCalculator().calculatePrayerTimes(21.4225, 39.8262),
            hijriDate = null,
            quranRepo = quranRepo
        )
        val systemText = payload
            .getJSONObject("systemInstruction")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")

        assertTrue(systemText.contains("حمزة أملال"))
        assertTrue(systemText.contains("2 باكالوريا"))
        assertTrue(systemText.contains("@LPOLVOXD1"))
        assertTrue(systemText.contains("@LPOLVO"))
        assertTrue(systemText.contains("0694102047"))
        assertTrue(systemText.contains("لا تخرج أبداً عن النطاق الإسلامي"))

        val sseLine = """data: {"candidates":[{"content":{"parts":[{"text":"السلام عليكم"}]}}]}"""
        assertEquals("السلام عليكم", repo.parseSseChunkText(sseLine))
        assertEquals("", repo.parseSseChunkText("data: [DONE]"))

        assertTrue(R.drawable.app_logo != 0)
        assertTrue(R.mipmap.ic_launcher != 0)
        assertTrue(R.mipmap.ic_launcher_round != 0)
    }

    @Test
    fun `verify arabic tts normalizer fixes quran pronunciation and strips markdown`() {
        val raw = "**تلاوة** القرآن الكريم في سورة الكهف و آية الكرسي https://example.com ▍"
        val normalized = com.example.audio.ArabicTtsNormalizer.normalizeForSpeech(raw)

        assertTrue("Expected القُرْآن in: $normalized", normalized.contains("القُرْآن"))
        assertTrue("Expected سُورَة in: $normalized", normalized.contains("سُورَة"))
        assertTrue("Expected آيَة in: $normalized", normalized.contains("آيَة"))
        assertTrue(!normalized.contains("**"))
        assertTrue(!normalized.contains("https://"))
        assertTrue(!normalized.contains("▍"))

        val withPrefix = "التمسك بالقرآن والقرآن والعمل إن شاء الله."
        val normalizedPrefix = com.example.audio.ArabicTtsNormalizer.normalizeForSpeech(withPrefix)
        assertTrue("Expected بالقُرْآن in: $normalizedPrefix", normalizedPrefix.contains("بالقُرْآن"))
        assertTrue("Expected والقُرْآن in: $normalizedPrefix", normalizedPrefix.contains("والقُرْآن"))
        assertTrue("Expected إِنْ شَاءَ اللَّهُ in: $normalizedPrefix", normalizedPrefix.contains("إِنْ شَاءَ اللَّهُ"))
    }

    @Test
    fun `verify arabic tts chunk splitter splits long replies cleanly`() {
        val longText = buildString {
            repeat(20) { idx ->
                append("هذه جملة إسلامية مفيدة رقم $idx عن القُرْآن الكَرِيم. ")
            }
        }
        val chunks = com.example.audio.ArabicTtsNormalizer.splitIntoSpeechChunks(longText, maxChunkChars = 220)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 220 && it.isNotBlank() })
    }

    @Test
    fun `verify onboarding preferences defaults false and persists true in DataStore`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = com.example.data.repository.OnboardingPreferences(context)

        prefs.setHasCompletedOnboarding(false)
        assertEquals(false, prefs.hasCompletedOnboarding())

        prefs.setHasCompletedOnboarding(true)
        assertEquals(true, prefs.hasCompletedOnboarding())
    }

    @Test
    fun `verify complete hadith arabic localization covers all 7 books with zero english leaks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.HadithRepository(context)

        val expectedCounts = mapOf(
            "ara-nawawi" to 1,
            "ara-muslim" to 57,
            "ara-bukhari" to 97,
            "ara-abudawud" to 43,
            "ara-tirmidhi" to 49,
            "ara-nasai" to 51,
            "ara-ibnmajah" to 38
        )

        val hasAsciiLetters = Regex("[A-Za-z]")
        expectedCounts.forEach { (colId, expectedSize) ->
            val sections = kotlinx.coroutines.runBlocking { repo.getSections(colId) }
            assertEquals("Unexpected section count for $colId", expectedSize, sections.size)
            sections.forEach { sec ->
                assertTrue(
                    "Found leaked English letter in $colId section ${sec.id}: ${sec.nameAr}",
                    !hasAsciiLetters.containsMatchIn(sec.nameAr)
                )
            }
        }

        // Exact check for Sahih Muslim chapters reported in screenshots
        val muslim = kotlinx.coroutines.runBlocking { repo.getSections("ara-muslim") }.associateBy { it.id }
        assertEquals("المقدمة", muslim["0"]?.nameAr)
        assertEquals("كتاب الإيمان", muslim["1"]?.nameAr)
        assertEquals("كتاب الطهارة", muslim["2"]?.nameAr)
        assertEquals("كتاب الحيض", muslim["3"]?.nameAr)
        assertEquals("كتاب الصلاة", muslim["4"]?.nameAr)
        assertEquals("كتاب المساجد ومواضع الصلاة", muslim["5"]?.nameAr)
        assertEquals("كتاب صلاة المسافرين وقصرها", muslim["6"]?.nameAr)
    }

    @Test
    fun `verify hadith repository parses remote metadata and translates grades cleanly to arabic`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.HadithRepository(context)

        val sampleMuslimJson = """
            {
              "metadata": {
                "sections": {
                  "0": "Introduction",
                  "1": "The Book of Faith",
                  "2": "The Book of Purification"
                },
                "section_detail": {
                  "1": { "hadithnumber_first": 93, "hadithnumber_last": 533 }
                }
              }
            }
        """.trimIndent()
        val parsedSections = repo.parseSections("ara-muslim", sampleMuslimJson)
        assertEquals(3, parsedSections.size)
        assertEquals("المقدمة", parsedSections[0].nameAr)
        assertEquals("كتاب الإيمان", parsedSections[1].nameAr)
        assertEquals(441, parsedSections[1].hadithCount)
        assertEquals("كتاب الطهارة", parsedSections[2].nameAr)

        val sampleHadithsJson = """
            {
              "hadiths": [
                {
                  "hadithnumber": 1,
                  "arabicnumber": 1,
                  "text": "الطُّهُورُ شَطْرُ الإِيمَانِ",
                  "grades": [{ "name": "Al-Albani", "grade": "Hasan Sahih" }]
                }
              ]
            }
        """.trimIndent()
        val parsedHadiths = repo.parseHadiths("ara-tirmidhi", sampleHadithsJson)
        assertEquals(1, parsedHadiths.size)
        assertEquals("حسن صحيح", parsedHadiths[0].grade)
    }

    @Test
    fun `verify hadith bookmark toggle saves and removes persisted entries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)
        val item = com.example.data.model.HadithBookmark(
            collectionId = "ara-muslim",
            sectionId = "1",
            sectionName = "كتاب الإيمان",
            hadithNumber = "1",
            text = "بُنِيَ الإِسْلَامُ عَلَى خَمْسٍ"
        )
        val afterAdd = prefs.toggleHadithBookmark(item)
        assertTrue(afterAdd.any { it.hadithNumber == "1" && it.collectionId == "ara-muslim" })

        val afterRemove = prefs.toggleHadithBookmark(item)
        assertTrue(afterRemove.none { it.hadithNumber == "1" && it.collectionId == "ara-muslim" })
    }
}


