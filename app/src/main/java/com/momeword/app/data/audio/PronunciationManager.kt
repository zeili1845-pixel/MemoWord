package com.momeword.app.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import com.momeword.app.domain.model.AccentPreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Reliable 3-tier pronunciation engine for words, phrases, idioms, and full example sentences:
 * 1. Short headwords/phrases: Real human UK/US pronunciation audio (Youdao dictvoice, disk-cached)
 *    with seamless fallback to neural online speech (Baidu TTS) and offline Android TTS.
 * 2. Full example sentences & idioms: Natural online neural English speech (Baidu UK/US TTS,
 *    SHA-256 disk-cached for instant offline replay) with automatic Android TextToSpeech fallback
 *    (now properly declaring TTS_SERVICE <queries> for Android 11–17 and locale-cascading UK -> US -> EN).
 */
class PronunciationManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val httpClient = OkHttpClient.Builder()
        .retryOnConnectionFailure(true)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val audioCacheDir = File(context.cacheDir, "pronunciation_audio").apply { mkdirs() }
    private var mediaPlayer: MediaPlayer? = null
    private var activeSpeakJob: Job? = null
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false
    @Volatile
    private var pendingTtsSpeak: Pair<String, AccentPreference>? = null

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    runCatching {
                        tts?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                    }
                    pendingTtsSpeak?.let { (text, accent) ->
                        pendingTtsSpeak = null
                        scope.launch { speakWithTts(text, accent) }
                    }
                }
            }
        }
    }

    fun speakWordOrPhrase(text: String, accent: AccentPreference) {
        val clean = sanitizeSpeechText(text)
        if (clean.isEmpty()) return
        val wordCount = clean.split(Regex("\\s+")).size
        if (wordCount > 4) {
            speakSentence(clean, accent)
            return
        }
        activeSpeakJob?.cancel()
        activeSpeakJob = scope.launch {
            // Tier 1: Real human word audio (Youdao)
            val wordFile = getOrDownloadYoudaoWordAudio(clean, accent)
            if (wordFile != null && playLocalFile(wordFile)) return@launch

            // Tier 2: Neural online English TTS (Baidu)
            val neuralFile = getOrDownloadSentenceAudio(clean, accent)
            if (neuralFile != null && playLocalFile(neuralFile)) return@launch

            // Tier 3: Offline Android TextToSpeech
            speakWithTts(clean, accent)
        }
    }

    fun speakSentence(sentence: String, accent: AccentPreference) {
        val clean = sanitizeSpeechText(sentence).take(220)
        if (clean.isEmpty()) return
        activeSpeakJob?.cancel()
        activeSpeakJob = scope.launch {
            // Tier 1: Natural online English sentence speech (works on ALL Android phones, disk-cached!)
            val audioFile = getOrDownloadSentenceAudio(clean, accent)
            if (audioFile != null && playLocalFile(audioFile)) return@launch

            // Tier 2: Offline Android TextToSpeech fallback
            speakWithTts(clean, accent)
        }
    }

    private suspend fun getOrDownloadYoudaoWordAudio(text: String, accent: AccentPreference): File? =
        withContext(Dispatchers.IO) {
            val safeName = "word_${accent.key.lowercase()}_${sha256Hex(text.lowercase()).take(24)}.mp3"
            val target = File(audioCacheDir, safeName)
            if (isValidCachedAudio(target)) return@withContext target

            runCatching {
                val encoded = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
                val url = "https://dict.youdao.com/dictvoice?audio=$encoded&type=${accent.code}"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) MomeWord/1.1")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    if (!isValidAudioPayload(bytes)) return@runCatching null
                    target.writeBytes(bytes)
                    target
                }
            }.getOrNull()
        }

    private suspend fun getOrDownloadSentenceAudio(text: String, accent: AccentPreference): File? =
        withContext(Dispatchers.IO) {
            val safeName = "sent_${accent.key.lowercase()}_${sha256Hex(text.lowercase()).take(24)}.mp3"
            val target = File(audioCacheDir, safeName)
            if (isValidCachedAudio(target)) return@withContext target

            val lan = if (accent == AccentPreference.UK) "uk" else "en"
            runCatching {
                val encoded = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
                val url = "https://fanyi.baidu.com/gettts?lan=$lan&text=$encoded&spd=4&source=web"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 MomeWord/1.1")
                    .header("Referer", "https://fanyi.baidu.com/")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    if (contentType.contains("json") || contentType.contains("html") || contentType.contains("text")) {
                        return@runCatching null
                    }
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    if (!isValidAudioPayload(bytes)) return@runCatching null
                    target.writeBytes(bytes)
                    target
                }
            }.getOrNull()
        }

    private fun isValidCachedAudio(file: File): Boolean =
        file.exists() && file.length() > 800L

    private fun isValidAudioPayload(bytes: ByteArray): Boolean {
        if (bytes.size <= 800) return false
        // Reject accidentally returned JSON/HTML error bodies
        val first = bytes[0].toInt().toChar()
        if (first == '{' || first == '<' || first == '[') return false
        return true
    }

    private fun playLocalFile(file: File): Boolean {
        return runCatching {
            stopMediaPlayer()
            runCatching { tts?.stop() }
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    it.release()
                    if (mediaPlayer === it) mediaPlayer = null
                }
                setOnErrorListener { player, _, _ ->
                    player.release()
                    if (mediaPlayer === player) mediaPlayer = null
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            true
        }.getOrDefault(false)
    }

    private fun speakWithTts(text: String, accent: AccentPreference) {
        stopMediaPlayer()
        val engine = tts
        if (engine == null) {
            pendingTtsSpeak = text to accent
            initTts()
            return
        }
        if (!ttsReady) {
            pendingTtsSpeak = text to accent
            return
        }
        val candidates = if (accent == AccentPreference.UK) {
            listOf(Locale.UK, Locale.US, Locale.ENGLISH)
        } else {
            listOf(Locale.US, Locale.UK, Locale.ENGLISH)
        }
        for (locale in candidates) {
            val res = runCatching { engine.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                break
            }
        }
        engine.setSpeechRate(0.95f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mome_${System.nanoTime()}")
    }

    private fun stopMediaPlayer() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun release() {
        activeSpeakJob?.cancel()
        stopMediaPlayer()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }

    companion object {
        private fun sanitizeSpeechText(raw: String): String =
            raw.replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()

        private fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
