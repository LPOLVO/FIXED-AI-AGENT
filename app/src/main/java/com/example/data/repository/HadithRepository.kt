package com.example.data.repository

import android.content.Context
import com.example.data.model.HadithCollection
import com.example.data.model.HadithItem
import com.example.data.model.HadithSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class HadithRepository(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val cacheDir = File(context.cacheDir, "hadith_cache").apply { mkdirs() }

    val collections = listOf(
        HadithCollection("ara-nawawi", "الأربعون النووية", "40 Hadith Nawawi", "الإمام النووي", "42", reciterName = "الشيخ أحمد النفيس"),
        HadithCollection("ara-bukhari", "صحيح البخاري", "Sahih al-Bukhari", "الإمام البخاري", "7563"),
        HadithCollection("ara-muslim", "صحيح مسلم", "Sahih Muslim", "الإمام مسلم", "5362"),
        HadithCollection("ara-abudawud", "سنن أبي داود", "Sunan Abu Dawud", "الإمام أبو داود", "4590"),
        HadithCollection("ara-tirmidhi", "جامع الترمذي", "Jami at-Tirmidhi", "الإمام الترمذي", "3891"),
        HadithCollection("ara-nasai", "سنن النسائي", "Sunan an-Nasa'i", "الإمام النسائي", "5662"),
        HadithCollection("ara-ibnmajah", "سنن ابن ماجه", "Sunan Ibn Majah", "الإمام ابن ماجه", "4332")
    )

    private var cachedNawawi: List<HadithItem>? = null

    suspend fun getSections(collectionId: String): List<HadithSection> = withContext(Dispatchers.IO) {
        val catalogSections = HadithBookCatalog.getSectionsForCollection(collectionId)
        if (catalogSections.isNotEmpty()) {
            return@withContext catalogSections
        }

        val cacheFile = File(cacheDir, "sections_$collectionId.json")
        if (cacheFile.exists()) {
            val cached = parseSections(collectionId, cacheFile.readText())
            if (cached.isNotEmpty()) return@withContext cached
        }

        try {
            val url = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/info.json"
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""
            if (response.isSuccessful && body.isNotBlank()) {
                val parsed = parseSectionsFromInfoJson(collectionId, body)
                if (parsed.isNotEmpty()) return@withContext parsed
            }
        } catch (_: Exception) {}

        emptyList()
    }

    internal fun parseSectionsFromInfoJson(collectionId: String, infoJsonStr: String): List<HadithSection> {
        val shortKey = collectionId.removePrefix("ara-")
        return try {
            val root = JSONObject(infoJsonStr)
            val colObj = root.optJSONObject(shortKey) ?: return emptyList()
            parseSections(collectionId, colObj.toString())
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseSections(collectionId: String, jsonStr: String): List<HadithSection> {
        val list = mutableListOf<HadithSection>()
        try {
            val root = JSONObject(jsonStr)
            val metadata = root.optJSONObject("metadata") ?: return emptyList()
            val sectionsObj = metadata.optJSONObject("sections")
                ?: metadata.optJSONObject("section")
                ?: return emptyList()
            val sectionDetails = metadata.optJSONObject("section_detail")

            val keys = sectionsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val nameEn = sectionsObj.optString(key, "").trim()
                if (nameEn.isNotBlank()) {
                    var count: Int? = null
                    val det = sectionDetails?.optJSONObject(key)
                    if (det != null) {
                        val first = det.optInt("hadithnumber_first", -1)
                        val last = det.optInt("hadithnumber_last", -1)
                        if (first > 0 && last >= first) {
                            count = last - first + 1
                        }
                    }
                    list.add(
                        HadithBookCatalog.localizeSection(
                            collectionId = collectionId,
                            sectionId = key,
                            rawNameEn = nameEn,
                            hadithCount = count
                        )
                    )
                }
            }
            list.sortBy { it.id.toIntOrNull() ?: 9999 }
        } catch (_: Exception) {}
        return list
    }

    suspend fun getHadiths(collectionId: String, sectionId: String): List<HadithItem> = withContext(Dispatchers.IO) {
        if (collectionId == "ara-nawawi") {
            return@withContext getNawawiHadiths()
        }

        val cacheFile = File(cacheDir, "hadiths_${collectionId}_sec_$sectionId.json")
        if (cacheFile.exists()) {
            val cached = parseHadiths(collectionId, cacheFile.readText())
            if (cached.isNotEmpty()) return@withContext cached
        }

        val endpoints = listOf(
            "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/$collectionId/sections/$sectionId.min.json",
            "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/$collectionId/sections/$sectionId.json"
        )

        for (url in endpoints) {
            try {
                val request = Request.Builder().url(url).build()
                val response = httpClient.newCall(request).execute()
                if (!response.isSuccessful) continue
                val body = response.body?.string() ?: ""
                val hadiths = parseHadiths(collectionId, body)
                if (hadiths.isNotEmpty()) {
                    try { cacheFile.writeText(body) } catch (_: Exception) {}
                    return@withContext hadiths
                }
            } catch (_: Exception) {}
        }

        // Offline fallback sample hadith (strictly authentic text, no AI audio)
        listOf(
            HadithItem(
                hadithNumber = "1",
                text = "عَنْ أَمِيرِ الْمُؤْمِنِينَ أَبِي حَفْصٍ عُمَرَ بْنِ الْخَطَّابِ رَضِيَ اللَّهُ عَنْهُ قَالَ: سَمِعْتُ رَسُولَ اللَّهِ ﷺ يَقُولُ: «إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ فَهِجْرَتُهُ إِلَى اللَّهِ وَرَسُولِهِ، وَمَنْ كَانَتْ هِجْرَتُهُ لِدُنْيَا يُصِيبُهَا أَوِ امْرَأَةٍ يَنْكِحُهَا فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ».",
                grade = "صحيح متفق عليه",
                audioUrl = null
            )
        )
    }

    internal fun parseHadiths(collectionId: String, jsonStr: String): List<HadithItem> {
        val list = mutableListOf<HadithItem>()
        try {
            val root = JSONObject(jsonStr)
            val hadiths = root.optJSONArray("hadiths") ?: return emptyList()
            for (i in 0 until hadiths.length()) {
                val h = hadiths.optJSONObject(i) ?: continue
                val numRaw = h.opt("arabicnumber") ?: h.opt("hadithnumber") ?: (i + 1)
                val numStr = formatHadithNumber(numRaw.toString(), i + 1)
                val text = h.optString("text", "").trim()
                if (text.isNotBlank()) {
                    val gradesArr = h.optJSONArray("grades")
                    var rawGrade = ""
                    if (gradesArr != null && gradesArr.length() > 0) {
                        for (g in 0 until gradesArr.length()) {
                            val gObj = gradesArr.optJSONObject(g) ?: continue
                            val candidate = gObj.optString("grade", "").trim()
                            if (candidate.isNotBlank()) {
                                rawGrade = candidate
                                break
                            }
                        }
                    }
                    val localizedGrade = HadithBookCatalog.translateGrade(rawGrade, collectionId)
                    list.add(
                        HadithItem(
                            hadithNumber = numStr,
                            text = text,
                            grade = localizedGrade,
                            audioUrl = null
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        return list
    }

    private fun formatHadithNumber(raw: String, fallbackIndex: Int): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null" || trimmed == "0") return fallbackIndex.toString()
        val asDouble = trimmed.toDoubleOrNull() ?: return trimmed
        return if (asDouble % 1.0 == 0.0) {
            asDouble.toInt().toString()
        } else {
            trimmed
        }
    }

    /**
     * Complete 42 Hadiths of Imam Al-Nawawi loaded from local nawawi40.json asset,
     * paired with authentic human recitation audio by Sheikh Ahmad Al-Nafees.
     */
    fun getNawawiHadiths(): List<HadithItem> {
        cachedNawawi?.let { return it }
        val loaded = mutableListOf<HadithItem>()
        try {
            val jsonString = context.assets.open("nawawi40.json").use { input ->
                java.io.InputStreamReader(input).readText()
            }
            val arr = org.json.JSONArray(jsonString)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val num = obj.optInt("number", i + 1)
                val text = obj.optString("hadith", "")
                if (text.isNotBlank()) {
                    loaded.add(
                        HadithItem(
                            hadithNumber = num.toString(),
                            title = obj.optString("title", ""),
                            text = text,
                            grade = obj.optString("grade", "الأربعون النووية"),
                            audioUrl = obj.optString("audioUrl", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        val result = if (loaded.isNotEmpty()) {
            loaded
        } else {
            listOf(
                HadithItem(
                    hadithNumber = "1",
                    title = "الأعمال بالنيات",
                    text = "عَنْ عُمَرَ بْنِ الْخَطَّابِ رَضِيَ اللَّهُ عَنْهُ قَالَ: سَمِعْتُ رَسُولَ اللَّهِ ﷺ يَقُولُ: «إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى».",
                    grade = "صحيح البخاري ومسلم",
                    audioUrl = "https://raw.githubusercontent.com/mahmoodhamdi/nawawi_40_hadith_app/main/assets/audio/audio_1.mp3"
                )
            )
        }
        cachedNawawi = result
        return result
    }

    fun searchHadiths(query: String): List<HadithItem> {
        val q = query.trim()
        if (q.isEmpty()) return getNawawiHadiths()
        return getNawawiHadiths().filter {
            it.text.contains(q, ignoreCase = true) ||
                it.title.contains(q, ignoreCase = true) ||
                it.hadithNumber == q
        }
    }
}
