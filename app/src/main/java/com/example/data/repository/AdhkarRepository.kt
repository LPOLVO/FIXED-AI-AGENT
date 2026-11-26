package com.example.data.repository

import android.content.Context
import com.example.data.model.DhikrItem
import org.json.JSONArray
import java.io.InputStreamReader

class AdhkarRepository(private val context: Context) {

    private var cachedAdhkar: List<DhikrItem>? = null

    fun getCategories(): List<Pair<String, String>> = listOf(
        "all" to "الكل",
        "morning" to "أذكار الصباح",
        "evening" to "أذكار المساء",
        "after_prayer" to "بعد الصلاة",
        "sleep" to "أذكار النوم",
        "wake" to "الاستيقاظ",
        "daily" to "أدعية يومية"
    )

    fun getAdhkar(): List<DhikrItem> {
        cachedAdhkar?.let { return it }

        val list = mutableListOf<DhikrItem>()
        try {
            val jsonString = context.assets.open("adhkar.json").use { inputStream ->
                InputStreamReader(inputStream).readText()
            }
            val array = JSONArray(jsonString)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val cat = obj.optString("category", "morning")
                val title = obj.optString("title", "")
                val ar = obj.optString("arabic", "")
                val trans = obj.optString("translation", "")
                val reps = obj.optInt("repetitions", 1).coerceAtLeast(1)
                val audio = obj.optString("audioUrl", "").takeIf { it.isNotBlank() }
                val reciter = obj.optString("reciterName", "الشيخ حمد الدريهم")
                if (ar.isNotBlank()) {
                    list.add(
                        DhikrItem(
                            id = i + 1,
                            category = cat,
                            title = title,
                            arabic = ar,
                            translation = trans,
                            repetitions = reps,
                            currentCount = 0,
                            audioUrl = audio,
                            reciterName = reciter
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        cachedAdhkar = list
        return list
    }

    fun getByCategory(category: String): List<DhikrItem> {
        val all = getAdhkar()
        if (category == "all") return all
        return all.filter { it.category == category }
    }
}
