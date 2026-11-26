package com.example.data.repository

import android.content.Context
import com.example.data.model.NameOfAllah
import org.json.JSONArray
import java.io.InputStreamReader

class NamesRepository(private val context: Context) {
    private var cachedNames: List<NameOfAllah>? = null

    fun getNames(): List<NameOfAllah> {
        cachedNames?.let { return it }

        val list = mutableListOf<NameOfAllah>()
        try {
            val jsonString = context.assets.open("names.json").use { inputStream ->
                InputStreamReader(inputStream).readText()
            }
            val array = JSONArray(jsonString)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    NameOfAllah(
                        number = obj.optInt("number", i + 1),
                        arabic = obj.optString("arabic", ""),
                        transliteration = obj.optString("transliteration", ""),
                        meaningEn = obj.optString("meaning_en", ""),
                        audioUrl = obj.optString("audioUrl", "").takeIf { it.isNotBlank() }
                    )
                )
            }
        } catch (_: Exception) {}

        cachedNames = list
        return list
    }

    fun searchNames(query: String): List<NameOfAllah> {
        val q = query.trim()
        if (q.isEmpty()) return getNames()
        return getNames().filter {
            it.arabic.contains(q, ignoreCase = true) ||
            it.transliteration.contains(q, ignoreCase = true) ||
            it.meaningEn.contains(q, ignoreCase = true) ||
            it.number.toString() == q
        }
    }
}
