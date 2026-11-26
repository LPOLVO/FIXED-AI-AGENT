package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

@Immutable
data class AssistantSpeechState(
    val speakingMessageId: Long? = null,
    val isPreparing: Boolean = false,
    val isGeminiVoiceActive: Boolean = false,
    val statusNote: String? = null
)

/**
 * Cleans Markdown symbols and applies accurate Arabic diacritization rules to common
 * Qur'anic and Islamic words so both Gemini TTS and Android TTS pronounce words such as
 * "القُرْآن", "آيَة", "سُورَة", "الرَّحْمٰن" cleanly without misreading letters.
 */
object ArabicTtsNormalizer {

    private val MARKDOWN_LINK_REGEX = Regex("""\[([^\]]+)]\(([^)]+)\)""")
    private val URL_REGEX = Regex("""https?://\S+""")
    private val MULTISPACE_REGEX = Regex("""[ \t]{2,}""")
    private val MULTINEWLINE_REGEX = Regex("""\n{2,}""")

    private val WORD_RULES: List<Pair<Regex, String>> = listOf(
        // Fixes "القرآن" being misread as "قرأين" and handles attached Arabic prefixes (و/ب/ف/ك/ل)
        Regex("""(^|[\s«"(])([وبفكل]?)القرآن(?=$|[\s»").،؟!:])""") to "$1$2القُرْآن",
        Regex("""(^|[\s«"(])([وبف]?)قرآن([اً|ا]?)(?=$|[\s»").،؟!:])""") to "$1$2قُرْآن$3",
        Regex("""(^|[\s«"(])([وبفكل]?)القرآني(ة?)(?=$|[\s»").،؟!:])""") to "$1$2القُرْآنِيّ$3",
        // Sacred & frequently mispronounced Islamic terms
        Regex("""(^|[\s«"(])سورة(?=$|[\s»").،؟!:])""") to "$1سُورَة",
        Regex("""(^|[\s«"(])السورة(?=$|[\s»").،؟!:])""") to "$1السُّورَة",
        Regex("""(^|[\s«"(])آية(?=$|[\s»").،؟!:])""") to "$1آيَة",
        Regex("""(^|[\s«"(])آيات(?=$|[\s»").،؟!:])""") to "$1آيَات",
        Regex("""(^|[\s«"(])الآية(?=$|[\s»").،؟!:])""") to "$1الآيَة",
        Regex("""(^|[\s«"(])الرحمن(?=$|[\s»").،؟!:])""") to "$1الرَّحْمٰن",
        Regex("""(^|[\s«"(])الرحيم(?=$|[\s»").،؟!:])""") to "$1الرَّحِيم",
        Regex("""(^|[\s«"(])سبحانه وتعالى(?=$|[\s»").،؟!:])""") to "$1سُبْحَانَهُ وَتَعَالَى",
        Regex("""(^|[\s«"(])صلى الله عليه وسلم(?=$|[\s»").،؟!:])""") to "$1صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ",
        Regex("""(^|[\s«"(])عليه السلام(?=$|[\s»").،؟!:])""") to "$1عَلَيْهِ السَّلَامُ",
        Regex("""(^|[\s«"(])رضي الله عنه(ما|م|ن)?(?=$|[\s»").،؟!:])""") to "$1رَضِيَ اللَّهُ عَنْهُ$2",
        Regex("""(^|[\s«"(])عز وجل(?=$|[\s»").،؟!:])""") to "$1عَزَّ وَجَلَّ",
        Regex("""(^|[\s«"(])إن شاء الله(?=$|[\s»").،؟!:])""") to "$1إِنْ شَاءَ اللَّهُ",
        Regex("""(^|[\s«"(])ما شاء الله(?=$|[\s»").،؟!:])""") to "$1مَا شَاءَ اللَّهُ",
        Regex("""(^|[\s«"(])جزاك الله خيرا(?=$|[\s»").،؟!:])""") to "$1جَزَاكَ اللَّهُ خَيْراً",
        Regex("""(^|[\s«"(])بارك الله فيك(?=$|[\s»").،؟!:])""") to "$1بَارَكَ اللَّهُ فِيكَ",
        Regex("""(^|[\s«"(])المصحف(?=$|[\s»").،؟!:])""") to "$1المُصْحَف",
        Regex("""(^|[\s«"(])التجويد(?=$|[\s»").،؟!:])""") to "$1التَّجْوِيد",
        Regex("""(^|[\s«"(])الأذكار(?=$|[\s»").،؟!:])""") to "$1الأَذْكَار",
        Regex("""(^|[\s«"(])أذكار(?=$|[\s»").،؟!:])""") to "$1أَذْكَار",
        Regex("""(^|[\s«"(])القبلة(?=$|[\s»").،؟!:])""") to "$1القِبْلَة",
        Regex("""(^|[\s«"(])السنة النبوية(?=$|[\s»").،؟!:])""") to "$1السُّنَّة النَّبَوِيَّة",
        Regex("""(^|[\s«"(])الحديث الشريف(?=$|[\s»").،؟!:])""") to "$1الحَدِيث الشَّرِيف",
        Regex("""(^|[\s«"(])الله(?=$|[\s»").،؟!:])""") to "$1اللَّه",
        Regex("""(^|[\s«"(])بالله(?=$|[\s»").،؟!:])""") to "$1بِاللَّه",
        Regex("""(^|[\s«"(])والله(?=$|[\s»").،؟!:])""") to "$1وَاللَّه",
        Regex("""(^|[\s«"(])لله(?=$|[\s»").،؟!:])""") to "$1لِلَّه"
    )

    fun normalizeForSpeech(rawText: String): String {
        if (rawText.isBlank()) return ""
        var text = rawText
            .replace("▍", "")
            .replace(MARKDOWN_LINK_REGEX, "$1")
            .replace(URL_REGEX, "")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace("~~", "")

        // Remove Markdown headers and list bullets cleanly while keeping natural pauses
        text = text.lines().joinToString("\n") { line ->
            line.trimStart()
                .removePrefix("###")
                .removePrefix("##")
                .removePrefix("#")
                .removePrefix("•")
                .removePrefix("-")
                .removePrefix("*")
                .trim()
        }

        WORD_RULES.forEach { (regex, replacement) ->
            text = text.replace(regex, replacement)
        }

        text = text
            .replace(MULTINEWLINE_REGEX, ". ")
            .replace("\n", "، ")
            .replace(MULTISPACE_REGEX, " ")
            .trim()

        return text
    }

    fun splitIntoSpeechChunks(text: String, maxChunkChars: Int = 520): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        if (clean.length <= maxChunkChars) return listOf(clean)

        val chunks = mutableListOf<String>()
        val sentenceParts = clean.split(Regex("""(?<=[.؟!،\n])\s+"""))
        val current = StringBuilder()

        for (part in sentenceParts) {
            val trimmed = part.trim()
            if (trimmed.isEmpty()) continue
            if (current.length + trimmed.length + 1 <= maxChunkChars) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(trimmed)
            } else {
                if (current.isNotEmpty()) {
                    chunks.add(current.toString())
                    current.clear()
                }
                if (trimmed.length <= maxChunkChars) {
                    current.append(trimmed)
                } else {
                    // Split overly long sentence by words
                    var idx = 0
                    while (idx < trimmed.length) {
                        var end = (idx + maxChunkChars).coerceAtMost(trimmed.length)
                        if (end < trimmed.length) {
                            val spaceBack = trimmed.lastIndexOf(' ', end)
                            if (spaceBack > idx + 80) end = spaceBack
                        }
                        chunks.add(trimmed.substring(idx, end).trim())
                        idx = end
                        while (idx < trimmed.length && trimmed[idx] == ' ') idx++
                    }
                }
            }
        }
        if (current.isNotEmpty()) {
            chunks.add(current.toString())
        }
        return chunks
    }
}

/**
 * Plays Islamic Assistant responses in a calm, deep male Arabic voice using Android's
 * TextToSpeech engine paired with [ArabicTtsNormalizer] so Qur'anic and Islamic terms
 * ("القُرْآن", "سُورَة", "آيَة") are pronounced accurately without requiring an API key.
 */
class GeminiArabicSpeechPlayer(
    private val context: Context,
    var onBeforeSpeak: (() -> Unit)? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AssistantSpeechState())
    val state: StateFlow<AssistantSpeechState> = _state.asStateFlow()

    private var activeSpeakJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    private var ttsReady = false
    private var fallbackTts: TextToSpeech? = null
    private var onFallbackUtteranceDone: ((String?) -> Unit)? = null

    init {
        initFallbackTts()
    }

    private fun initFallbackTts() {
        var ref: TextToSpeech? = null
        ref = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val arLocale = java.util.Locale.forLanguageTag("ar")
                val res = ref?.setLanguage(arLocale)
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                    res != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ttsReady) {
                    ref?.setLanguage(java.util.Locale.getDefault())
                    ttsReady = true
                }
                configureDeepMaleFallbackVoice(ref)
            }
        }
        ref.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                onFallbackUtteranceDone?.invoke(utteranceId)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onFallbackUtteranceDone?.invoke(utteranceId)
            }
        })
        fallbackTts = ref
    }

    private fun configureDeepMaleFallbackVoice(tts: TextToSpeech?) {
        tts ?: return
        try {
            val voices = tts.voices.orEmpty()
            val arabicMale = voices.firstOrNull { voice ->
                val isArabic = voice.locale?.language.equals("ar", ignoreCase = true)
                val lower = voice.name.lowercase(java.util.Locale.ROOT)
                isArabic && (
                    lower.contains("male") ||
                        lower.contains("arz") ||
                        lower.contains("ard") ||
                        lower.contains("are") ||
                        lower.contains("-m-")
                    )
            } ?: voices.firstOrNull { it.locale?.language.equals("ar", ignoreCase = true) }

            if (arabicMale != null) {
                tts.voice = arabicMale
            }
            tts.setPitch(0.76f)
            tts.setSpeechRate(0.93f)
        } catch (_: Exception) {
        }
    }

    fun speak(messageId: Long, rawText: String) {
        val normalized = ArabicTtsNormalizer.normalizeForSpeech(rawText)
        if (normalized.isBlank()) return

        stop()
        onBeforeSpeak?.invoke()

        activeSpeakJob = scope.launch {
            _state.value = AssistantSpeechState(
                speakingMessageId = messageId,
                isPreparing = false,
                isGeminiVoiceActive = false,
                statusNote = null
            )

            if (isActive && ttsReady) {
                speakWithFallbackTtsSuspending(normalized, messageId)
            }
            if (isActive) {
                _state.value = AssistantSpeechState()
            }
        }
    }

    private suspend fun speakWithFallbackTtsSuspending(text: String, messageId: Long) {
        val tts = fallbackTts ?: return
        val chunks = ArabicTtsNormalizer.splitIntoSpeechChunks(text, maxChunkChars = 420)
        for (idx in chunks.indices) {
            val utteranceId = "fallback_${messageId}_$idx"
            suspendCancellableCoroutine<Unit> { cont ->
                onFallbackUtteranceDone = { finishedId ->
                    if (finishedId == utteranceId && cont.isActive) {
                        cont.resume(Unit)
                    }
                }
                tts.speak(chunks[idx], TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                cont.invokeOnCancellation {
                    try { tts.stop() } catch (_: Exception) {}
                }
            }
            delay(50L)
        }
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    fun stop() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        releaseMediaPlayer()
        try { fallbackTts?.stop() } catch (_: Exception) {}
        onFallbackUtteranceDone = null
        _state.value = AssistantSpeechState()
    }

    fun release() {
        stop()
        scope.cancel()
        try { fallbackTts?.shutdown() } catch (_: Exception) {}
        fallbackTts = null
    }
}
