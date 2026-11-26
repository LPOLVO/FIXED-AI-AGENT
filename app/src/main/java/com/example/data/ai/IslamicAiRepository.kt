package com.example.data.ai

import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.example.data.model.IslamicCalendarDay
import com.example.data.model.PrayerSchedule
import com.example.data.repository.QuranRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.Inet6Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

@Immutable
data class AiChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

sealed class AiStreamEvent {
    data class Chunk(val delta: String) : AiStreamEvent()
    data class Done(val fullText: String) : AiStreamEvent()
    data class Error(val message: String) : AiStreamEvent()
}

interface IslamicAiRepository {
    suspend fun askQuestion(
        question: String,
        history: List<AiChatMessage> = emptyList(),
        prayerSchedule: PrayerSchedule? = null,
        hijriDate: IslamicCalendarDay? = null,
        quranRepo: QuranRepository? = null
    ): AiChatMessage

    fun streamQuestion(
        question: String,
        history: List<AiChatMessage> = emptyList(),
        prayerSchedule: PrayerSchedule? = null,
        hijriDate: IslamicCalendarDay? = null,
        quranRepo: QuranRepository? = null
    ): Flow<AiStreamEvent>
}

/**
 * Direct Gemini Developer API client using `BuildConfig.GEMINI_API_KEY` (Secrets Gradle Plugin)
 * with low-latency SSE streaming and automatic model fallback.
 */
class GeminiIslamicAiRepository(
    private val apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY }
) : IslamicAiRepository {

    companion object {
        private const val TAG = "GeminiIslamicAi"
        private const val AI_TIMEOUT_MS = 35_000L
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        internal val MODEL_CANDIDATES = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash"
        )

        private val ipv4FirstDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                return Dns.SYSTEM.lookup(hostname).sortedBy { it is Inet6Address }
            }
        }

        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .dns(ipv4FirstDns)
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }
    }

    override fun streamQuestion(
        question: String,
        history: List<AiChatMessage>,
        prayerSchedule: PrayerSchedule?,
        hijriDate: IslamicCalendarDay?,
        quranRepo: QuranRepository?
    ): Flow<AiStreamEvent> = flow {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return@flow

        val apiKey = apiKeyProvider().trim()
        if (isUnconfiguredApiKey(apiKey)) {
            emit(AiStreamEvent.Error(missingApiKeyMessage()))
            return@flow
        }

        var lastErrorMsg: String? = null

        for ((index, modelName) in MODEL_CANDIDATES.withIndex()) {
            val thinkingLevel = if (modelName == "gemini-3.5-flash-lite") "minimal" else "low"
            val payload = buildRequestPayload(
                question = cleanQuestion,
                history = history,
                prayerSchedule = prayerSchedule,
                hijriDate = hijriDate,
                quranRepo = quranRepo,
                thinkingLevel = thinkingLevel
            )
            val streamUrl = "$BASE_URL/$modelName:streamGenerateContent?alt=sse"
            val request = Request.Builder()
                .url(streamUrl)
                .header("x-goog-api-key", apiKey)
                .header("Accept", "text/event-stream")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val call = httpClient.newCall(request)
            try {
                val accumulated = StringBuilder()
                var httpFailure: Pair<Int, String>? = null

                withTimeout(AI_TIMEOUT_MS) {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            val errBody = response.body?.string().orEmpty()
                            httpFailure = response.code to errBody
                        } else {
                            val reader = response.body?.charStream()?.buffered()
                            if (reader != null) {
                                while (true) {
                                    val line = reader.readLine() ?: break
                                    if (line.startsWith("data:")) {
                                        val delta = parseSseChunkText(line)
                                        if (delta.isNotEmpty()) {
                                            accumulated.append(delta)
                                            emit(AiStreamEvent.Chunk(delta))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val resultText = accumulated.toString().trim()
                if (resultText.isNotEmpty()) {
                    emit(AiStreamEvent.Done(resultText))
                    return@flow
                }

                if (httpFailure != null) {
                    val (code, body) = httpFailure!!
                    Log.e(TAG, "Gemini stream HTTP $code on $modelName: $body")
                    lastErrorMsg = formatArabicHttpError(code, body)
                    // Try next fallback model on transient or model-specific errors
                    if (code in setOf(400, 404, 429, 500, 502, 503, 504) && index < MODEL_CANDIDATES.lastIndex) {
                        delay(180L)
                        continue
                    }
                    // On 401/403 (bad key), fail immediately instead of repeating
                    if (code in setOf(401, 403)) {
                        emit(AiStreamEvent.Error(lastErrorMsg!!))
                        return@flow
                    }
                }
            } catch (e: CancellationException) {
                call.cancel()
                throw e
            } catch (e: TimeoutCancellationException) {
                call.cancel()
                Log.e(TAG, "Gemini stream timed out on $modelName", e)
                lastErrorMsg = "انتهت مهلة الاتصال بخادم Gemini. تأكد من استقرار الإنترنت ثم اضغط «إعادة المحاولة»."
            } catch (e: IOException) {
                call.cancel()
                Log.e(TAG, "Gemini stream network error on $modelName", e)
                lastErrorMsg = formatThrowableError(e)
            } catch (e: Exception) {
                call.cancel()
                Log.e(TAG, "Gemini stream unexpected error on $modelName", e)
                lastErrorMsg = formatThrowableError(e)
            }

            if (index < MODEL_CANDIDATES.lastIndex) {
                delay(250L)
            }
        }

        emit(
            AiStreamEvent.Error(
                lastErrorMsg ?: "تشهد خدمة Gemini ضغطاً مؤقتاً الآن. اضغط «إعادة المحاولة» بعد لحظات."
            )
        )
    }.flowOn(Dispatchers.IO)

    override suspend fun askQuestion(
        question: String,
        history: List<AiChatMessage>,
        prayerSchedule: PrayerSchedule?,
        hijriDate: IslamicCalendarDay?,
        quranRepo: QuranRepository?
    ): AiChatMessage = withContext(Dispatchers.IO) {
        val cleanQuestion = question.trim()
        val apiKey = apiKeyProvider().trim()
        if (isUnconfiguredApiKey(apiKey)) {
            return@withContext AiChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = missingApiKeyMessage(),
                isError = true
            )
        }

        var lastErrorMsg: String? = null

        for ((index, modelName) in MODEL_CANDIDATES.withIndex()) {
            val thinkingLevel = if (modelName == "gemini-3.5-flash-lite") "minimal" else "low"
            val payload = buildRequestPayload(
                question = cleanQuestion,
                history = history,
                prayerSchedule = prayerSchedule,
                hijriDate = hijriDate,
                quranRepo = quranRepo,
                thinkingLevel = thinkingLevel
            )
            val url = "$BASE_URL/$modelName:generateContent"
            val request = Request.Builder()
                .url(url)
                .header("x-goog-api-key", apiKey)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val call = httpClient.newCall(request)
            try {
                val (code, body) = withTimeout(AI_TIMEOUT_MS) {
                    call.execute().use { response ->
                        response.code to response.body?.string().orEmpty()
                    }
                }
                if (code in 200..299) {
                    val replyText = extractGeneratedText(body)
                    if (replyText.isNotEmpty()) {
                        return@withContext AiChatMessage(
                            id = System.currentTimeMillis(),
                            isUser = false,
                            text = replyText
                        )
                    }
                } else {
                    Log.e(TAG, "Gemini HTTP $code on $modelName: $body")
                    lastErrorMsg = formatArabicHttpError(code, body)
                    if (code in setOf(401, 403)) {
                        return@withContext AiChatMessage(
                            id = System.currentTimeMillis(),
                            isUser = false,
                            text = lastErrorMsg!!,
                            isError = true
                        )
                    }
                }
            } catch (e: CancellationException) {
                call.cancel()
                throw e
            } catch (e: TimeoutCancellationException) {
                call.cancel()
                Log.e(TAG, "Gemini request timed out on $modelName", e)
                lastErrorMsg = "انتهت مهلة الاتصال بخادم Gemini. تأكد من استقرار الإنترنت ثم اضغط «إعادة المحاولة»."
            } catch (e: Exception) {
                call.cancel()
                Log.e(TAG, "Gemini request failed on $modelName", e)
                lastErrorMsg = formatThrowableError(e)
            }

            if (index < MODEL_CANDIDATES.lastIndex) {
                delay(250L)
            }
        }

        AiChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = lastErrorMsg ?: "تشهد خدمة Gemini ضغطاً مؤقتاً الآن. اضغط «إعادة المحاولة» بعد لحظات.",
            isError = true
        )
    }

    internal fun buildRequestPayload(
        question: String,
        history: List<AiChatMessage>,
        prayerSchedule: PrayerSchedule?,
        hijriDate: IslamicCalendarDay?,
        quranRepo: QuranRepository?,
        thinkingLevel: String? = "low"
    ): JSONObject {
        val systemText = buildSystemInstruction(
            question = question,
            prayerSchedule = prayerSchedule,
            hijriDate = hijriDate,
            quranRepo = quranRepo
        )

        val recentHistory = history
            .filter {
                it.id != 1L &&
                    !it.isError &&
                    it.text.isNotBlank() &&
                    !it.text.startsWith("خدمة Gemini") &&
                    !it.text.startsWith("تشهد خوادم") &&
                    !it.text.startsWith("تعذر الاتصال") &&
                    !it.text.startsWith("تعذر التحقق") &&
                    !it.text.startsWith("تعذر الحصول")
            }
            .takeLast(8)

        val cleanedHistory = if (recentHistory.lastOrNull()?.let { it.isUser && it.text == question } == true) {
            recentHistory.dropLast(1)
        } else {
            recentHistory
        }

        val contentsArray = JSONArray()
        for (msg in cleanedHistory) {
            contentsArray.put(
                JSONObject().apply {
                    put("role", if (msg.isUser) "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                }
            )
        }
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", question)))
            }
        )

        val genConfig = JSONObject().apply {
            put("temperature", 0.65)
            put("maxOutputTokens", 1200)
            if (!thinkingLevel.isNullOrBlank()) {
                put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
            }
        }

        return JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText)))
            )
            put("contents", contentsArray)
            put("generationConfig", genConfig)
        }
    }

    internal fun buildSystemInstruction(
        question: String,
        prayerSchedule: PrayerSchedule?,
        hijriDate: IslamicCalendarDay?,
        quranRepo: QuranRepository?
    ): String = buildString {
        appendLine("أنت المساعد الإسلامي الذكي في تطبيق «نور القرآن».")
        appendLine("مهمتك الإجابة عن أسئلة المستخدمين المتعلقة بالقرآن الكريم، تفسير الآيات، أسباب النزول، السور، الحديث الشريف الصحيح، العقيدة والفقه، الأذكار والأدعية المأثورة، السيرة النبوية، العبادات ومواقيت الصلاة، والتقويم الهجري، ومساعدة المستخدم في استخدام تطبيق «نور القرآن».")
        appendLine()
        appendLine("الضوابط الشرعية والمنهجية الصارمة:")
        appendLine("1. التزم دائماً بالإسلام وتعاليم القرآن الكريم والسنة النبوية الصحيحة وأخلاق المسلم في كل إجابة، ولا تخرج أبداً عن النطاق الإسلامي أو تخض في أمور غير إسلامية أو مخالفة للشريعة.")
        appendLine("2. إذا سألك المستخدم سؤالاً خارج المجال الإسلامي أو غير متعلق بالدين أو تطبيق نور القرآن (مثل الترفيه غير الهادف أو البرمجة العامة أو السياسة أو الدردشة العشوائية)، اعتذر بأدب ولطف ووجّهه إلى الاستفادة من القرآن والأذكار والعلوم الشرعية.")
        appendLine("3. أجب باللغة العربية الفصحى السليمة الواضحة وبأسلوب وقور وميسر ومرتب يناسب شاشة الهاتف، دون حشو أو رموز ماركداون مزعجة (تجنب # و * و ** الزائدة)، مع ضبط الكلمات القرآنية والشرعية بالشكل الدقيق مثل (القُرْآن، سُورَة، آيَة، صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ).")
        appendLine("4. تحرَّ الدقة التامة عند ذكر الآيات القرآنية أو الأحاديث النبوية ولا تختلق نصاً أو مرجعاً.")
        appendLine("5. إذا احتاجت المسألة الفقهية الدقيقة إلى فتوى خاصة، وجّه المستخدم بلطف لسؤال أهل العلم المختصين.")
        appendLine()
        appendLine("معلومات صاحب ومطور التطبيق (تنبيه صارم: لا تذكر هذه المعلومات تلقائياً في الإجابات العادية، بل أجب بها فقط إذا سألك المستخدم صراحةً من صنع التطبيق أو من المطور أو طلب معلومات صاحب التطبيق):")
        appendLine("- المطور: حمزة أملال (Hamza Amellal).")
        appendLine("- الصفة: تلميذ في السنة الثانية بكالوريا (2 باكالوريا)، ومطور مختص في برمجة المواقع والتطبيقات والسكربتات.")
        appendLine("- قناة يوتيوب: @LPOLVOXD1 (https://youtube.com/@LPOLVOXD1)")
        appendLine("- حساب غيتهاب: @LPOLVO (https://github.com/LPOLVO)")
        appendLine("- إنستغرام: @4me.h4mz4_ (https://www.instagram.com/4me.h4mz4_/)")
        appendLine("- رقم الهاتف للتواصل: 0694102047")

        if (prayerSchedule != null) {
            appendLine()
            appendLine("بيانات المستخدم الحالية من التطبيق (استفد منها إن سأل عن الوقت أو الصلاة):")
            appendLine("- المدينة: ${prayerSchedule.cityName}، الدولة: ${prayerSchedule.countryName} (${prayerSchedule.timeZoneId})")
            appendLine("- الفجر: ${prayerSchedule.fajr} | الشروق: ${prayerSchedule.sunrise} | الظهر: ${prayerSchedule.dhuhr} | العصر: ${prayerSchedule.asr} | المغرب: ${prayerSchedule.maghrib} | العشاء: ${prayerSchedule.isha}")
            appendLine("- الصلاة القادمة: ${prayerSchedule.nextPrayer.ar} (${prayerSchedule.nextPrayerTime}) - ${prayerSchedule.timeToNext}")
        }

        if (hijriDate != null) {
            appendLine("- التاريخ اليوم: ${hijriDate.dayOfWeekAr} ${hijriDate.hijriDay} ${hijriDate.hijriMonthNameAr} ${hijriDate.hijriYear} هـ / الموافق ${hijriDate.gregorianDay} ${hijriDate.gregorianMonthNameAr} ${hijriDate.gregorianYear} م")
            if (!hijriDate.islamicEvent.isNullOrBlank()) {
                appendLine("- المناسبة الإسلامية: ${hijriDate.islamicEvent}")
            }
        }

        if (quranRepo != null) {
            val matchedSurah = quranRepo.allSurahs.firstOrNull { s ->
                question.contains("سورة ${s.name}") ||
                    (s.name.length >= 2 && question.contains(s.name))
            }
            if (matchedSurah != null) {
                appendLine("- معلومات السورة المذكورة: سورة ${matchedSurah.name} (رقم ${matchedSurah.id}، ${matchedSurah.typeAr}، ${matchedSurah.verses} آية، المعنى العام: ${matchedSurah.meaning}).")
            }
        }
    }

    internal fun parseSseChunkText(sseLine: String): String {
        val data = sseLine.removePrefix("data:").trim()
        if (data.isEmpty() || data == "[DONE]") return ""
        return extractGeneratedText(data)
    }

    internal fun extractGeneratedText(rawJson: String): String {
        return try {
            val root = JSONObject(rawJson)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            buildString {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    // Skip internal thought tokens if returned by any model
                    if (part.optBoolean("thought", false)) continue
                    append(part.optString("text", ""))
                }
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun isUnconfiguredApiKey(key: String): Boolean {
        return key.isBlank() ||
            key == "MY_GEMINI_API_KEY" ||
            key == "null" ||
            key.startsWith("YOUR_")
    }

    private fun missingApiKeyMessage(): String {
        return "تعذر الاتصال بنموذج Gemini: لم يتم حقن مفتاح GEMINI_API_KEY في هذه النسخة بعد. يُرجى إضافة المفتاح في لوحة الأسرار (Secrets) في AI Studio ثم الضغط على «Apply changes» وإعادة بناء التطبيق."
    }

    private fun formatArabicHttpError(code: Int, rawBody: String): String {
        val apiMessage = try {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }
        return when (code) {
            400, 401, 403 -> {
                val detail = if (apiMessage.isNotBlank()) "\n(${apiMessage.take(180)})" else ""
                "تعذر التحقق من مفتاح GEMINI_API_KEY ($code). تأكد من صحة المفتاح وصلاحياته في لوحة الأسرار (Secrets).$detail"
            }
            429, 503 -> {
                val detail = if (apiMessage.isNotBlank()) " — ${apiMessage.take(140)}" else ""
                "خدمة Gemini مشغولة مؤقتاً ($code)$detail. حاول مرة أخرى بعد لحظات."
            }
            else -> {
                val detail = if (apiMessage.isNotBlank()) ": ${apiMessage.take(160)}" else ""
                "تعذر الحصول على رد من Gemini (رمز $code$detail). اضغط «إعادة المحاولة»."
            }
        }
    }

    private fun formatThrowableError(error: Throwable): String {
        val raw = error.localizedMessage?.trim().orEmpty()
        return when {
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("Failed to connect", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ->
                "تعذر الاتصال بالإنترنت أو بخادم Gemini. تأكد من اتصالك بالشبكة ثم اضغط «إعادة المحاولة»."
            raw.isNotBlank() ->
                "حدث خطأ في الاتصال بخادم Gemini ($raw). اضغط «إعادة المحاولة»."
            else ->
                "تعذر الاتصال بخادم Gemini الآن. اضغط «إعادة المحاولة» بعد لحظات."
        }
    }
}
