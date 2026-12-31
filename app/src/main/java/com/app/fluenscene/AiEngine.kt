package com.app.fluenscene

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONException

/** Carries a message that is safe to show to the learner as is. */
open class AiException(message: String) : Exception(message)

/** The AI declined this content; asking again gives the same result. */
class AiBlockedException(message: String) : AiException(message)

/** An allowance ran out: trying again straight away will not help. */
class AiLimitException(message: String) : AiException(message)

enum class AiMode { OFF, GEMINI, GROQ }

/** Values that can be changed in Firebase Remote Config without an app update. */
object AiConfig {
    private val defaults = mapOf<String, Any>(
        "gemini_model" to "gemini-3.5-flash-lite",
        "daily_ai_requests" to 100L,
        "daily_subtitle_minutes" to 180L
    )

    private fun config(): FirebaseRemoteConfig? = runCatching { FirebaseRemoteConfig.getInstance() }.getOrNull()

    fun refresh() {
        val config = config() ?: return
        config.setDefaultsAsync(defaults).continueWithTask { config.fetchAndActivate() }
    }

    val model: String
        get() = config()?.getString("gemini_model")?.takeIf { it.isNotBlank() } ?: defaults.getValue("gemini_model") as String

    private fun limit(key: String): Int =
        (config()?.getLong(key)?.takeIf { it > 0 } ?: defaults.getValue(key) as Long).toInt()

    val dailyRequests: Int get() = limit("daily_ai_requests")
    val dailySubtitleMinutes: Int get() = limit("daily_subtitle_minutes")
}

/** Everyone shares one Gemini allowance, so each phone gets a fair part of it per day. */
object AiAllowance {
    private fun prefs(context: Context) = context.getSharedPreferences("FluenSceneAiUsage", Context.MODE_PRIVATE)

    private fun used(context: Context, kind: String): Int =
        prefs(context).let { if (it.getLong("day_$kind", -1L) == todayEpochDay()) it.getInt(kind, 0) else 0 }

    private fun add(context: Context, kind: String, amount: Int) {
        val total = used(context, kind) + amount
        prefs(context).edit().putLong("day_$kind", todayEpochDay()).putInt(kind, total).apply()
    }

    fun requestsLeft(context: Context) = (AiConfig.dailyRequests - used(context, "requests")).coerceAtLeast(0)
    fun recordRequest(context: Context) = add(context, "requests", 1)

    fun subtitleSecondsLeft(context: Context) =
        (AiConfig.dailySubtitleMinutes * 60 - used(context, "subtitle_seconds")).coerceAtLeast(0)
    fun recordSubtitles(context: Context, seconds: Int) = add(context, "subtitle_seconds", seconds)
}

object AiEngine {
    /** A learner's own Groq key wins, because it does not use the shared allowance. */
    fun mode(context: Context, userId: String): AiMode = when {
        looksLikeGroqKey(UserPreferences.getApiKey(context, userId)) -> AiMode.GROQ
        UserPreferences.isFreeAiOn(context, userId) -> AiMode.GEMINI
        else -> AiMode.OFF
    }

    suspend fun chat(context: Context, userId: String, user: String, system: String? = null, temperature: Double = 0.3): String =
        when (mode(context, userId)) {
            AiMode.GROQ -> GroqClient.chat(UserPreferences.getApiKey(context, userId), user, system, temperature)
            AiMode.GEMINI -> {
                if (AiAllowance.requestsLeft(context) == 0) {
                    throw AiLimitException("You have used today's free AI help. It comes back tomorrow.")
                }
                GeminiClient.chat(user, system).also { AiAllowance.recordRequest(context) }
            }
            AiMode.OFF -> throw AiException("Turn on free AI in Settings to see what this line means. No key needed.")
        }
}

data class TranscriptSegment(val startSec: Double, val endSec: Double, val text: String)

object GeminiClient {
    private const val CHAT_TIMEOUT_MS = 45_000L
    private const val AUDIO_TIMEOUT_MS = 180_000L

    private fun model(system: String?, timeoutMs: Long, config: GenerationConfig? = null) =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = AiConfig.model,
            generationConfig = config,
            systemInstruction = system?.let { content { text(it) } },
            requestOptions = RequestOptions(timeoutInMillis = timeoutMs)
        )

    private suspend fun <T> friendly(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: AiException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.w("FluenSceneAi", "Gemini request failed", e)
        throw geminiError(e)
    }

    suspend fun chat(user: String, system: String?): String = friendly {
        model(system, CHAT_TIMEOUT_MS).generateContent(user).text?.takeIf { it.isNotBlank() }
            ?: throw AiException("The AI had no answer for that. Try again.")
    }

    private val segmentSchema = Schema.array(
        Schema.obj(mapOf("start" to Schema.string(), "end" to Schema.string(), "text" to Schema.string()))
    )

    /** [durationSec] bounds the answer, since a model can invent times past the end of the audio. */
    suspend fun transcribe(audio: ByteArray, durationSec: Double): List<TranscriptSegment> {
        val prompt = """
            Transcribe the English speech in this film audio as subtitles.
            Return one entry per subtitle, in order, at most 12 words and 6 seconds each.
            "start" and "end" are times from the beginning of this audio, written as MM:SS.s, for example 01:07.4.
            Write only words that are really spoken. Skip music, noise and silence. Return an empty array if nobody speaks.
        """.trimIndent()
        val request: Content = content {
            inlineData(audio, "audio/mp4")
            text(prompt)
        }
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = segmentSchema
        }
        var attempt = 0
        while (true) {
            try {
                return friendly {
                    parseSegments(model(null, AUDIO_TIMEOUT_MS, config).generateContent(request).text, durationSec)
                }
            } catch (e: AiLimitException) {
                // The per-minute limit clears by itself; a used-up day does not.
                if (attempt++ == 2) throw e
                delay(30_000L * attempt)
            }
        }
    }
}

fun geminiError(e: Exception): AiException = when (e) {
    is QuotaExceededException -> AiLimitException("FluenScene's free AI is very busy right now. Try again in a while.")
    is PromptBlockedException, is ContentBlockedException, is ResponseStoppedException ->
        AiBlockedException("The AI could not answer for this part.")
    is UnsupportedUserLocationException -> AiException("Free AI is not available in your country. You can add your own Groq key in Settings.")
    is RequestTimeoutException -> AiException("The AI took too long to answer. Check your internet and try again.")
    is ServiceDisabledException, is APINotConfiguredException -> AiException("Free AI is not available right now. Try again later.")
    else -> AiException("The AI could not be reached. Check your internet and that FluenScene was installed from Google Play.")
}

/** Reads "01:07.4", "1:02:03" or "67.4" as seconds. */
fun parseClock(value: String): Double? {
    val parts = value.trim().replace(',', '.').split(":").map { it.toDoubleOrNull() ?: return null }
    if (parts.size > 3 || parts.any { it < 0 || !it.isFinite() }) return null
    return parts.fold(0.0) { total, part -> total * 60 + part }
}

/** Drops entries with impossible times and keeps subtitles from overlapping. */
fun parseSegments(json: String?, durationSec: Double): List<TranscriptSegment> {
    val entries = try {
        JSONArray(json.orEmpty())
    } catch (e: JSONException) {
        throw AiException("The AI sent subtitles FluenScene could not read. Try again.")
    }
    val segments = (0 until entries.length()).mapNotNull { i ->
        val entry = entries.optJSONObject(i) ?: return@mapNotNull null
        val start = parseClock(entry.optString("start")) ?: return@mapNotNull null
        val text = entry.optString("text").trim()
        if (text.isEmpty() || start >= durationSec) return@mapNotNull null
        val end = parseClock(entry.optString("end"))?.takeIf { it > start } ?: (start + 2.0)
        TranscriptSegment(start, end.coerceAtMost(minOf(durationSec, start + 10.0)), text)
    }.sortedBy { it.startSec }
    return segments.mapIndexed { i, segment ->
        val next = segments.getOrNull(i + 1)?.startSec ?: return@mapIndexed segment
        if (next > segment.startSec) segment.copy(endSec = minOf(segment.endSec, next)) else segment
    }
}
