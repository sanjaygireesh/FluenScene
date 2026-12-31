package com.app.fluenscene

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

fun groqErrorMessage(code: Int): String = when (code) {
    401, 403 -> "Groq did not accept your API key. Check it in Settings."
    429 -> "You have reached Groq's free limit for now. Wait a minute and try again."
    in 500..599 -> "Groq is having trouble right now. Try again in a moment."
    else -> "Groq returned an error ($code). Try again in a moment."
}

object GroqClient {
    private const val BASE = "https://api.groq.com/openai/v1"
    private const val CHAT_MODEL = "openai/gpt-oss-20b"

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw AiException(groqErrorMessage(response.code))
                body
            }
        } catch (e: IOException) {
            throw AiException("No connection to Groq. Check your internet and try again.")
        }
    }

    suspend fun chat(apiKey: String, user: String, system: String? = null, temperature: Double = 0.3): String {
        val messages = JSONArray()
        if (system != null) messages.put(JSONObject().put("role", "system").put("content", system))
        messages.put(JSONObject().put("role", "user").put("content", user))
        val payload = JSONObject().put("model", CHAT_MODEL).put("temperature", temperature).put("messages", messages)
        val request = Request.Builder()
            .url("$BASE/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val body = execute(request)
        return try {
            JSONObject(body).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        } catch (e: Exception) {
            throw AiException("Groq sent an answer FluenScene could not read. Try again.")
        }
    }

    /** Throws [AiException] when the key does not work. Uses no tokens. */
    suspend fun checkKey(apiKey: String) {
        execute(Request.Builder().url("$BASE/models").addHeader("Authorization", "Bearer $apiKey").build())
    }
}

private val GROQ_KEY = Regex("gsk_[A-Za-z0-9_-]{16,}")

fun looksLikeGroqKey(key: String) = GROQ_KEY.matches(key)

/** A quiz is only usable when every question has four options and a valid answer. */
fun isValidQuiz(quiz: JSONArray?): Boolean {
    if (quiz == null || quiz.length() != 15) return false
    return (0 until quiz.length()).all { i ->
        val question = quiz.optJSONObject(i) ?: return@all false
        val options = question.optJSONArray("options") ?: return@all false
        question.optString("q").isNotBlank() && options.length() == 4 && question.optInt("ans", -1) in 0..3
    }
}
