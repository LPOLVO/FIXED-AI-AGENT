package com.example.data.repository

import android.content.Context
import com.example.data.model.Ayah
import com.example.data.model.JuzInfo
import com.example.data.model.Reciter
import com.example.data.model.SurahMeta
import com.example.data.model.TranslationOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class QuranRepository(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val cacheDir = File(context.cacheDir, "quran_cache").apply { mkdirs() }

    val allSurahs: List<SurahMeta> = listOf(
        SurahMeta(1, "الفاتحة", "Al-Fatihah", "The Opening", 7, "meccan"),
        SurahMeta(2, "البقرة", "Al-Baqarah", "The Cow", 286, "medinan"),
        SurahMeta(3, "آل عمران", "Ali 'Imran", "Family of Imran", 200, "medinan"),
        SurahMeta(4, "النساء", "An-Nisa", "The Women", 176, "medinan"),
        SurahMeta(5, "المائدة", "Al-Ma'idah", "The Table Spread", 120, "medinan"),
        SurahMeta(6, "الأنعام", "Al-An'am", "The Cattle", 165, "meccan"),
        SurahMeta(7, "الأعراف", "Al-A'raf", "The Heights", 206, "meccan"),
        SurahMeta(8, "الأنفال", "Al-Anfal", "The Spoils of War", 75, "medinan"),
        SurahMeta(9, "التوبة", "At-Tawbah", "The Repentance", 129, "medinan"),
        SurahMeta(10, "يونس", "Yunus", "Jonah", 109, "meccan"),
        SurahMeta(11, "هود", "Hud", "Hud", 123, "meccan"),
        SurahMeta(12, "يوسف", "Yusuf", "Joseph", 111, "meccan"),
        SurahMeta(13, "الرعد", "Ar-Ra'd", "The Thunder", 43, "medinan"),
        SurahMeta(14, "إبراهيم", "Ibrahim", "Abraham", 52, "meccan"),
        SurahMeta(15, "الحجر", "Al-Hijr", "The Rocky Tract", 99, "meccan"),
        SurahMeta(16, "النحل", "An-Nahl", "The Bee", 128, "meccan"),
        SurahMeta(17, "الإسراء", "Al-Isra", "The Night Journey", 111, "meccan"),
        SurahMeta(18, "الكهف", "Al-Kahf", "The Cave", 110, "meccan"),
        SurahMeta(19, "مريم", "Maryam", "Mary", 98, "meccan"),
        SurahMeta(20, "طه", "Taha", "Ta-Ha", 135, "meccan"),
        SurahMeta(21, "الأنبياء", "Al-Anbiya", "The Prophets", 112, "meccan"),
        SurahMeta(22, "الحج", "Al-Hajj", "The Pilgrimage", 78, "medinan"),
        SurahMeta(23, "المؤمنون", "Al-Mu'minun", "The Believers", 118, "meccan"),
        SurahMeta(24, "النور", "An-Nur", "The Light", 64, "medinan"),
        SurahMeta(25, "الفرقان", "Al-Furqan", "The Criterion", 77, "meccan"),
        SurahMeta(26, "الشعراء", "Ash-Shu'ara", "The Poets", 227, "meccan"),
        SurahMeta(27, "النمل", "An-Naml", "The Ant", 93, "meccan"),
        SurahMeta(28, "القصص", "Al-Qasas", "The Stories", 88, "meccan"),
        SurahMeta(29, "العنكبوت", "Al-Ankabut", "The Spider", 69, "meccan"),
        SurahMeta(30, "الروم", "Ar-Rum", "The Romans", 60, "meccan"),
        SurahMeta(31, "لقمان", "Luqman", "Luqman", 34, "meccan"),
        SurahMeta(32, "السجدة", "As-Sajdah", "The Prostration", 30, "meccan"),
        SurahMeta(33, "الأحزاب", "Al-Ahzab", "The Combined Forces", 73, "medinan"),
        SurahMeta(34, "سبأ", "Saba", "Sheba", 54, "meccan"),
        SurahMeta(35, "فاطر", "Fatir", "Originator", 45, "meccan"),
        SurahMeta(36, "يس", "Ya-Sin", "Ya Sin", 83, "meccan"),
        SurahMeta(37, "الصافات", "As-Saffat", "Those Ranged in Ranks", 182, "meccan"),
        SurahMeta(38, "ص", "Sad", "The Letter Sad", 88, "meccan"),
        SurahMeta(39, "الزمر", "Az-Zumar", "The Groups", 75, "meccan"),
        SurahMeta(40, "غافر", "Ghafir", "The Forgiver", 85, "meccan"),
        SurahMeta(41, "فصلت", "Fussilat", "Explained in Detail", 54, "meccan"),
        SurahMeta(42, "الشورى", "Ash-Shura", "The Consultation", 53, "meccan"),
        SurahMeta(43, "الزخرف", "Az-Zukhruf", "The Ornaments of Gold", 89, "meccan"),
        SurahMeta(44, "الدخان", "Ad-Dukhan", "The Smoke", 59, "meccan"),
        SurahMeta(45, "الجاثية", "Al-Jathiyah", "The Crouching", 37, "meccan"),
        SurahMeta(46, "الأحقاف", "Al-Ahqaf", "The Wind-Curved Sandhills", 35, "meccan"),
        SurahMeta(47, "محمد", "Muhammad", "Muhammad", 38, "medinan"),
        SurahMeta(48, "الفتح", "Al-Fath", "The Victory", 29, "medinan"),
        SurahMeta(49, "الحجرات", "Al-Hujurat", "The Rooms", 18, "medinan"),
        SurahMeta(50, "ق", "Qaf", "The Letter Qaf", 45, "meccan"),
        SurahMeta(51, "الذاريات", "Adh-Dhariyat", "The Winnowing Winds", 60, "meccan"),
        SurahMeta(52, "الطور", "At-Tur", "The Mount", 49, "meccan"),
        SurahMeta(53, "النجم", "An-Najm", "The Star", 62, "meccan"),
        SurahMeta(54, "القمر", "Al-Qamar", "The Moon", 55, "meccan"),
        SurahMeta(55, "الرحمن", "Ar-Rahman", "The Beneficent", 78, "medinan"),
        SurahMeta(56, "الواقعة", "Al-Waqi'ah", "The Inevitable", 96, "meccan"),
        SurahMeta(57, "الحديد", "Al-Hadid", "The Iron", 29, "medinan"),
        SurahMeta(58, "المجادلة", "Al-Mujadila", "She That Disputeth", 22, "medinan"),
        SurahMeta(59, "الحشر", "Al-Hashr", "The Exile", 24, "medinan"),
        SurahMeta(60, "الممتحنة", "Al-Mumtahanah", "She That Is Examined", 13, "medinan"),
        SurahMeta(61, "الصف", "As-Saf", "The Ranks", 14, "medinan"),
        SurahMeta(62, "الجمعة", "Al-Jumu'ah", "The Congregation", 11, "medinan"),
        SurahMeta(63, "المنافقون", "Al-Munafiqun", "The Hypocrites", 11, "medinan"),
        SurahMeta(64, "التغابن", "At-Taghabun", "The Mutual Disillusion", 18, "medinan"),
        SurahMeta(65, "الطلاق", "At-Talaq", "The Divorce", 12, "medinan"),
        SurahMeta(66, "التحريم", "At-Tahrim", "The Prohibition", 12, "medinan"),
        SurahMeta(67, "الملك", "Al-Mulk", "The Sovereignty", 30, "meccan"),
        SurahMeta(68, "القلم", "Al-Qalam", "The Pen", 52, "meccan"),
        SurahMeta(69, "الحاقة", "Al-Haqqah", "The Reality", 52, "meccan"),
        SurahMeta(70, "المعارج", "Al-Ma'arij", "The Ascending Stairways", 44, "meccan"),
        SurahMeta(71, "نوح", "Nuh", "Noah", 28, "meccan"),
        SurahMeta(72, "الجن", "Al-Jinn", "The Jinn", 28, "meccan"),
        SurahMeta(73, "المزمل", "Al-Muzzammil", "The Enshrouded One", 20, "meccan"),
        SurahMeta(74, "المدثر", "Al-Muddaththir", "The Cloaked One", 56, "meccan"),
        SurahMeta(75, "القيامة", "Al-Qiyamah", "The Resurrection", 40, "meccan"),
        SurahMeta(76, "الإنسان", "Al-Insan", "The Man", 31, "medinan"),
        SurahMeta(77, "المرسلات", "Al-Mursalat", "The Emissaries", 50, "meccan"),
        SurahMeta(78, "النبأ", "An-Naba", "The Tidings", 40, "meccan"),
        SurahMeta(79, "النازعات", "An-Nazi'at", "Those Who Drag Forth", 46, "meccan"),
        SurahMeta(80, "عبس", "Abasa", "He Frowned", 42, "meccan"),
        SurahMeta(81, "التكوير", "At-Takwir", "The Overthrowing", 29, "meccan"),
        SurahMeta(82, "الانفطار", "Al-Infitar", "The Cleaving", 19, "meccan"),
        SurahMeta(83, "المطففين", "Al-Mutaffifin", "Defrauding", 36, "meccan"),
        SurahMeta(84, "الانشقاق", "Al-Inshiqaq", "The Sundering", 25, "meccan"),
        SurahMeta(85, "البروج", "Al-Buruj", "The Mansions of the Stars", 22, "meccan"),
        SurahMeta(86, "الطارق", "At-Tariq", "The Nightcomer", 17, "meccan"),
        SurahMeta(87, "الأعلى", "Al-A'la", "The Most High", 19, "meccan"),
        SurahMeta(88, "الغاشية", "Al-Ghashiyah", "The Overwhelming", 26, "meccan"),
        SurahMeta(89, "الفجر", "Al-Fajr", "The Dawn", 30, "meccan"),
        SurahMeta(90, "البلد", "Al-Balad", "The City", 20, "meccan"),
        SurahMeta(91, "الشمس", "Ash-Shams", "The Sun", 15, "meccan"),
        SurahMeta(92, "الليل", "Al-Layl", "The Night", 21, "meccan"),
        SurahMeta(93, "الضحى", "Ad-Duhaa", "The Morning Hours", 11, "meccan"),
        SurahMeta(94, "الشرح", "Ash-Sharh", "The Relief", 8, "meccan"),
        SurahMeta(95, "التين", "At-Tin", "The Fig", 8, "meccan"),
        SurahMeta(96, "العلق", "Al-Alaq", "The Clot", 19, "meccan"),
        SurahMeta(97, "القدر", "Al-Qadr", "The Power", 5, "meccan"),
        SurahMeta(98, "البينة", "Al-Bayyinah", "The Clear Proof", 8, "medinan"),
        SurahMeta(99, "الزلزلة", "Az-Zalzalah", "The Earthquake", 8, "medinan"),
        SurahMeta(100, "العاديات", "Al-Adiyat", "The Chargers", 11, "meccan"),
        SurahMeta(101, "القارعة", "Al-Qari'ah", "The Calamity", 11, "meccan"),
        SurahMeta(102, "التكاثر", "At-Takathur", "The Rivalry in Worldly Increase", 8, "meccan"),
        SurahMeta(103, "العصر", "Al-Asr", "The Declining Day", 3, "meccan"),
        SurahMeta(104, "الهمزة", "Al-Humazah", "The Traducer", 9, "meccan"),
        SurahMeta(105, "الفيل", "Al-Fil", "The Elephant", 5, "meccan"),
        SurahMeta(106, "قريش", "Quraysh", "Quraysh", 4, "meccan"),
        SurahMeta(107, "الماعون", "Al-Ma'un", "The Small Kindnesses", 7, "meccan"),
        SurahMeta(108, "الكوثر", "Al-Kawthar", "The Abundance", 3, "meccan"),
        SurahMeta(109, "الكافرون", "Al-Kafirun", "The Disbelievers", 6, "meccan"),
        SurahMeta(110, "النصر", "An-Nasr", "The Divine Support", 3, "medinan"),
        SurahMeta(111, "المسد", "Al-Masad", "The Palm Fiber", 5, "meccan"),
        SurahMeta(112, "الإخلاص", "Al-Ikhlas", "The Sincerity", 4, "meccan"),
        SurahMeta(113, "الفلق", "Al-Falaq", "The Daybreak", 5, "meccan"),
        SurahMeta(114, "الناس", "An-Nas", "Mankind", 6, "meccan")
    )

    val reciters: List<Reciter> = listOf(
        Reciter("ar.alafasy", "مشاري راشد العفاسي", "Mishary Rashid Alafasy"),
        Reciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "Abdul Basit (Murattal)"),
        Reciter("ar.abdullahbasfar", "عبد الله بصفر", "Abdullah Basfar"),
        Reciter("ar.hudhaify", "علي بن عبد الرحمن الحذيفي", "Ali Al-Hudhaifi"),
        Reciter("ar.husary", "محمود خليل الحصري", "Mahmoud Khalil Al-Husary"),
        Reciter("ar.mahermuaiqly", "ماهر المعيقلي", "Maher Al Muaiqly"),
        Reciter("ar.abdurrahmaansudais", "عبد الرحمن السديس", "Abdurrahmaan As-Sudais"),
        Reciter("ar.saoodshuraym", "سعود الشريم", "Saood Ash-Shuraym")
    )

    val translations: List<TranslationOption> = listOf(
        TranslationOption("en.sahih", "English — Saheeh International", "en"),
        TranslationOption("en.hilali", "English — Hilali & Khan", "en"),
        TranslationOption("fr.hamidullah", "Français — Hamidullah", "fr"),
        TranslationOption("ur.jalandhry", "اردو — Jalandhry", "ur"),
        TranslationOption("id.indonesian", "Bahasa Indonesia", "id"),
        TranslationOption("tr.diyanet", "Türkçe — Diyanet", "tr")
    )

    val juzList: List<JuzInfo> = listOf(
        JuzInfo(1, "الجزء الأول", 1, "الفاتحة", 1),
        JuzInfo(2, "الجزء الثاني", 2, "البقرة", 142),
        JuzInfo(3, "الجزء الثالث", 2, "البقرة", 253),
        JuzInfo(4, "الجزء الرابع", 3, "آل عمران", 93),
        JuzInfo(5, "الجزء الخامس", 4, "النساء", 24),
        JuzInfo(6, "الجزء السادس", 4, "النساء", 148),
        JuzInfo(7, "الجزء السابع", 5, "المائدة", 82),
        JuzInfo(8, "الجزء الثامن", 6, "الأنعام", 111),
        JuzInfo(9, "الجزء التاسع", 7, "الأعراف", 88),
        JuzInfo(10, "الجزء العاشر", 8, "الأنفال", 41),
        JuzInfo(11, "الجزء الحادي عشر", 9, "التوبة", 93),
        JuzInfo(12, "الجزء الثاني عشر", 11, "هود", 6),
        JuzInfo(13, "الجزء الثالث عشر", 12, "يوسف", 53),
        JuzInfo(14, "الجزء الرابع عشر", 15, "الحجر", 1),
        JuzInfo(15, "الجزء الخامس عشر", 17, "الإسراء", 1),
        JuzInfo(16, "الجزء السادس عشر", 18, "الكهف", 75),
        JuzInfo(17, "الجزء السابع عشر", 21, "الأنبياء", 1),
        JuzInfo(18, "الجزء الثامن عشر", 23, "المؤمنون", 1),
        JuzInfo(19, "الجزء التاسع عشر", 25, "الفرقان", 21),
        JuzInfo(20, "الجزء العشرون", 27, "النمل", 56),
        JuzInfo(21, "الجزء الحادي والعشرون", 29, "العنكبوت", 46),
        JuzInfo(22, "الجزء الثاني والعشرون", 33, "الأحزاب", 31),
        JuzInfo(23, "الجزء الثالث والعشرون", 36, "يس", 28),
        JuzInfo(24, "الجزء الرابع والعشرون", 39, "الزمر", 32),
        JuzInfo(25, "الجزء الخامس والعشرون", 41, "فصلت", 47),
        JuzInfo(26, "الجزء السادس والعشرون", 46, "الأحقاف", 1),
        JuzInfo(27, "الجزء السابع والعشرون", 51, "الذاريات", 31),
        JuzInfo(28, "الجزء الثامن والعشرون", 58, "المجادلة", 1),
        JuzInfo(29, "الجزء التاسع والعشرون", 67, "الملك", 1),
        JuzInfo(30, "الجزء الثلاثون (عمّ)", 78, "النبأ", 1)
    )

    fun getSurahMeta(id: Int): SurahMeta? = allSurahs.find { it.id == id }

    fun searchSurahs(query: String): List<SurahMeta> {
        val q = query.trim()
        if (q.isEmpty()) return allSurahs
        return allSurahs.filter {
            it.name.contains(q, ignoreCase = true) ||
            it.nameEn.contains(q, ignoreCase = true) ||
            it.meaning.contains(q, ignoreCase = true) ||
            it.id.toString() == q
        }
    }

    /**
     * Loads Surah verses from offline bundle or network with caching
     */
    suspend fun getSurahVerses(
        surahId: Int,
        reciterId: String = "ar.alafasy",
        translationId: String = "en.sahih"
    ): Result<List<Ayah>> = withContext(Dispatchers.IO) {
        try {
            // First check embedded bundle for instant offline access
            val embedded = getEmbeddedSurah(surahId, reciterId)
            if (embedded != null) {
                return@withContext Result.success(embedded)
            }

            // Check disk cache
            val cacheFile = File(cacheDir, "surah_${surahId}_$translationId.json")
            if (cacheFile.exists()) {
                val cached = parseSurahJson(cacheFile.readText(), reciterId)
                if (cached.isNotEmpty()) return@withContext Result.success(cached)
            }

            // Fetch from AlQuran Cloud API
            val arabicUrl = "https://api.alquran.cloud/v1/surah/$surahId/quran-uthmani"
            val transUrl = "https://api.alquran.cloud/v1/surah/$surahId/$translationId"

            val arRequest = Request.Builder().url(arabicUrl).build()
            val arResponse = httpClient.newCall(arRequest).execute()
            val arBody = arResponse.body?.string() ?: ""

            var transMap = mapOf<Int, String>()
            try {
                val trRequest = Request.Builder().url(transUrl).build()
                val trResponse = httpClient.newCall(trRequest).execute()
                val trBody = trResponse.body?.string() ?: ""
                transMap = parseTranslations(trBody)
            } catch (_: Exception) {}

            val verses = parseArabicWithTranslations(arBody, transMap, reciterId)
            if (verses.isNotEmpty()) {
                // Save to cache
                try { cacheFile.writeText(arBody) } catch (_: Exception) {}
                Result.success(verses)
            } else {
                Result.failure(Exception("لم نتمكن من تحميل آيات السورة"))
            }
        } catch (e: Exception) {
            // Fallback to minimal placeholder if completely offline
            val meta = getSurahMeta(surahId)
            if (meta != null) {
                val fallbackList = List(meta.verses) { idx ->
                    Ayah(
                        number = idx + 1,
                        numberInSurah = idx + 1,
                        text = "آية رقم ${idx + 1} من سورة ${meta.name} (يرجى الاتصال بالإنترنت لتحميل النص القرآني الكامل)",
                        translation = "",
                        audioUrl = getReciterAudioUrl(reciterId, idx + 1)
                    )
                }
                Result.success(fallbackList)
            } else {
                Result.failure(e)
            }
        }
    }

    fun getReciterAudioUrl(reciterId: String, globalAyahNumber: Int): String {
        val bitrate = when (reciterId) {
            "ar.abdulbasitmurattal", "ar.abdullahbasfar", "ar.abdurrahmaansudais" -> "192"
            "ar.saoodshuraym" -> "64"
            else -> "128"
        }
        return "https://cdn.islamic.network/quran/audio/$bitrate/$reciterId/$globalAyahNumber.mp3"
    }

    fun getReciterFallbackAudioUrl(reciterId: String, globalAyahNumber: Int): String {
        return "https://cdn.islamic.network/quran/audio/64/$reciterId/$globalAyahNumber.mp3"
    }

    /**
     * Full continuous Surah MP3 audio URL (no gaps between verses) for all 8 reciters.
     */
    fun getContinuousSurahAudioUrl(reciterId: String, surahId: Int): String {
        val paddedSurah = surahId.coerceIn(1, 114).toString().padStart(3, '0')
        val serverPath = when (reciterId) {
            "ar.alafasy" -> "mishary-alafasy/r1"
            "ar.abdulbasitmurattal" -> "abdulbasit-abdulsamad/r3"
            "ar.abdullahbasfar" -> "abdullah-basfar/r1"
            "ar.hudhaify" -> "ali-hudhaifi/r1"
            "ar.husary" -> "mahmoud-husary/r1"
            "ar.mahermuaiqly" -> "maher-muaiqly/r1"
            "ar.abdurrahmaansudais" -> "abdulrahman-sudais/r1"
            "ar.saoodshuraym" -> "saud-shuraim/r1"
            else -> "mishary-alafasy/r1"
        }
        return "https://cdn.mp3quran.net/audio/$serverPath/$paddedSurah.mp3"
    }

    fun getContinuousSurahFallbackUrl(reciterId: String, surahId: Int): String {
        val safeSurah = surahId.coerceIn(1, 114)
        return "https://cdn.islamic.network/quran/audio-surah/128/$reciterId/$safeSurah.mp3"
    }

    private fun parseTranslations(jsonStr: String): Map<Int, String> {
        val map = mutableMapOf<Int, String>()
        try {
            val root = JSONObject(jsonStr)
            val ayahs = root.getJSONObject("data").getJSONArray("ayahs")
            for (i in 0 until ayahs.length()) {
                val a = ayahs.getJSONObject(i)
                map[a.getInt("numberInSurah")] = a.getString("text")
            }
        } catch (_: Exception) {}
        return map
    }

    private fun parseArabicWithTranslations(
        arJson: String,
        transMap: Map<Int, String>,
        reciterId: String
    ): List<Ayah> {
        val list = mutableListOf<Ayah>()
        try {
            val root = JSONObject(arJson)
            val ayahs = root.getJSONObject("data").getJSONArray("ayahs")
            for (i in 0 until ayahs.length()) {
                val a = ayahs.getJSONObject(i)
                val globalNum = a.getInt("number")
                val inSurahNum = a.getInt("numberInSurah")
                val text = a.getString("text")
                val trans = transMap[inSurahNum] ?: ""
                val audioUrl = getReciterAudioUrl(reciterId, globalNum)

                list.add(
                    Ayah(
                        number = globalNum,
                        numberInSurah = inSurahNum,
                        text = text,
                        translation = trans,
                        audioUrl = audioUrl
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    private fun parseSurahJson(jsonStr: String, reciterId: String): List<Ayah> {
        return parseArabicWithTranslations(jsonStr, emptyMap(), reciterId)
    }

    /**
     * Built-in preloaded text for essential Surahs to guarantee instant offline reading
     */
    private fun getEmbeddedSurah(surahId: Int, reciterId: String): List<Ayah>? {
        return when (surahId) {
            1 -> listOf(
                Ayah(1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful.", getReciterAudioUrl(reciterId, 1)),
                Ayah(2, 2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "[All] praise is [due] to Allah, Lord of the worlds -", getReciterAudioUrl(reciterId, 2)),
                Ayah(3, 3, "الرَّحْمَٰنِ الرَّحِيمِ", "The Entirely Merciful, the Especially Merciful,", getReciterAudioUrl(reciterId, 3)),
                Ayah(4, 4, "مَالِكِ يَوْمِ الدِّينِ", "Sovereign of the Day of Recompense.", getReciterAudioUrl(reciterId, 4)),
                Ayah(5, 5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help.", getReciterAudioUrl(reciterId, 5)),
                Ayah(6, 6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", "Guide us to the straight path -", getReciterAudioUrl(reciterId, 6)),
                Ayah(7, 7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.", getReciterAudioUrl(reciterId, 7))
            )
            112 -> listOf(
                Ayah(6222, 1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say, He is Allah, [who is] One,", getReciterAudioUrl(reciterId, 6222)),
                Ayah(6223, 2, "اللَّهُ الصَّمَدُ", "Allah, the Eternal Refuge.", getReciterAudioUrl(reciterId, 6223)),
                Ayah(6224, 3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,", getReciterAudioUrl(reciterId, 6224)),
                Ayah(6225, 4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Nor is there to Him any equivalent.", getReciterAudioUrl(reciterId, 6225))
            )
            113 -> listOf(
                Ayah(6226, 1, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "Say, I seek refuge in the Lord of daybreak", getReciterAudioUrl(reciterId, 6226)),
                Ayah(6227, 2, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created", getReciterAudioUrl(reciterId, 6227)),
                Ayah(6228, 3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles", getReciterAudioUrl(reciterId, 6228)),
                Ayah(6229, 4, "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "And from the evil of the blowers in knots", getReciterAudioUrl(reciterId, 6229)),
                Ayah(6230, 5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.", getReciterAudioUrl(reciterId, 6230))
            )
            114 -> listOf(
                Ayah(6231, 1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "Say, I seek refuge in the Lord of mankind,", getReciterAudioUrl(reciterId, 6231)),
                Ayah(6232, 2, "مَلِكِ النَّاسِ", "The Sovereign of mankind.", getReciterAudioUrl(reciterId, 6232)),
                Ayah(6233, 3, "إِلَٰهِ النَّاسِ", "The God of mankind,", getReciterAudioUrl(reciterId, 6233)),
                Ayah(6234, 4, "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "From the evil of the retreating whisperer -", getReciterAudioUrl(reciterId, 6234)),
                Ayah(6235, 5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "Who whispers [evil] into the breasts of mankind -", getReciterAudioUrl(reciterId, 6235)),
                Ayah(6236, 6, "مِنَ الْجِنَّةِ وَالنَّاسِ", "From among the jinn and mankind.", getReciterAudioUrl(reciterId, 6236))
            )
            108 -> listOf(
                Ayah(6205, 1, "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ", "Indeed, We have granted you, [O Muhammad], al-Kawthar.", getReciterAudioUrl(reciterId, 6205)),
                Ayah(6206, 2, "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "So pray to your Lord and sacrifice [to Him alone].", getReciterAudioUrl(reciterId, 6206)),
                Ayah(6207, 3, "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ", "Indeed, your enemy is the one cut off.", getReciterAudioUrl(reciterId, 6207))
            )
            110 -> listOf(
                Ayah(6217, 1, "إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ", "When the victory of Allah has come and the conquest,", getReciterAudioUrl(reciterId, 6217)),
                Ayah(6218, 2, "وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللَّهِ أَفْوَاجًا", "And you see the people entering into the religion of Allah in multitudes,", getReciterAudioUrl(reciterId, 6218)),
                Ayah(6219, 3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۚ إِنَّهُ كَانَ تَوَّابًا", "Then exalt [Him] with praise of your Lord and ask forgiveness of Him. Indeed, He is ever Accepting of repentance.", getReciterAudioUrl(reciterId, 6219))
            )
            else -> null
        }
    }

    /**
     * Daily Verse for Home Screen
     */
    fun getDailyVerse(): Pair<SurahMeta, Ayah> {
        val dailyVerses = listOf(
            SurahMeta(2, "البقرة", "Al-Baqarah", "The Cow", 286, "medinan") to Ayah(
                255, 255,
                "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ",
                "Allah - there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep."
            ),
            SurahMeta(3, "آل عمران", "Ali 'Imran", "Family of Imran", 200, "medinan") to Ayah(
                139, 139,
                "وَلَا تَهِنُوا وَلَا تَحْزَنُوا وَأَنتُمُ الْأَعْلَوْنَ إِن كُنتُم مُّؤْمِنِينَ",
                "So do not weaken and do not grieve, and you will be superior if you are [true] believers."
            ),
            SurahMeta(94, "الشرح", "Ash-Sharh", "The Relief", 8, "meccan") to Ayah(
                5, 5,
                "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا • إِنَّ مَعَ الْعُسْرِ يُسْرًا",
                "For indeed, with hardship [will be] ease. Indeed, with hardship [will be] ease."
            ),
            SurahMeta(65, "الطلاق", "At-Talaq", "The Divorce", 12, "medinan") to Ayah(
                3, 3,
                "وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ ۚ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
                "And will provide for him from where he does not expect. And whoever relies upon Allah - then He is sufficient for him."
            ),
            SurahMeta(39, "الزمر", "Az-Zumar", "The Groups", 75, "meccan") to Ayah(
                53, 53,
                "قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا",
                "Say, 'O My servants who have transgressed against themselves, do not despair of the mercy of Allah. Indeed, Allah forgives all sins.'"
            )
        )
        val dayIndex = (System.currentTimeMillis() / (1000 * 60 * 60 * 24)).toInt() % dailyVerses.size
        return dailyVerses[dayIndex.coerceIn(0, dailyVerses.size - 1)]
    }
}
