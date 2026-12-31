package com.app.fluenscene

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

/** Local id used by people who try the app without signing in. Nothing under it reaches the cloud. */
const val GUEST_ID = "guest"

private fun prefs(context: Context): SharedPreferences =
    context.getSharedPreferences("FluenScenePrefs", Context.MODE_PRIVATE)

fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

// --------------------------------------------------------------------
// GUEST SESSION
// --------------------------------------------------------------------
object GuestSession {
    @Volatile
    var isActive = false
        private set

    fun restore(context: Context) {
        isActive = prefs(context).getBoolean("guest_mode", false)
    }

    fun start(context: Context) {
        isActive = true
        prefs(context).edit().putBoolean("guest_mode", true).apply()
    }

    fun end(context: Context) {
        isActive = false
        prefs(context).edit().remove("guest_mode").apply()
    }

    /** Moves everything a guest did on this device into the account they just signed in to. */
    fun migrateTo(context: Context, userId: String) {
        if (userId.isEmpty() || userId == GUEST_ID) return
        val p = prefs(context)
        val hadGuestData = p.all.keys.any { it.endsWith("_$GUEST_ID") }

        if (hadGuestData) {
            // Lists are merged so that neither side loses entries.
            val phrases = PhraseStore.load(context, userId)
            val known = phrases.map { it.text }.toSet()
            PhraseStore.save(context, userId, phrases + PhraseStore.load(context, GUEST_ID).filter { it.text !in known })
            val days = ActivityStore.activeDays(context, userId) + ActivityStore.activeDays(context, GUEST_ID)
            val editor = p.edit().putStringSet("active_days_$userId", days.map { it.toString() }.toSet())

            p.all.forEach { (key, value) ->
                if (!key.endsWith("_$GUEST_ID")) return@forEach
                val target = key.removeSuffix(GUEST_ID) + userId
                if (!p.contains(target) && target != "active_days_$userId" && target != "phrases_$userId") {
                    when (value) {
                        is String -> editor.putString(target, value)
                        is Boolean -> editor.putBoolean(target, value)
                        is Int -> editor.putInt(target, value)
                        is Long -> editor.putLong(target, value)
                    }
                }
                editor.remove(key)
            }
            editor.commit()

            val guestKey = UserPreferences.getApiKey(context, GUEST_ID)
            if (guestKey.isNotEmpty() && UserPreferences.getApiKey(context, userId).isEmpty()) {
                UserPreferences.saveApiKey(context, userId, guestKey)
            }
            UserPreferences.saveApiKey(context, GUEST_ID, "")
        }
        end(context)
    }
}

// --------------------------------------------------------------------
// LEARNING STATS (local first, mirrored to Firestore when signed in)
// --------------------------------------------------------------------
data class LearnerStats(val level: Int, val translations: Long, val seconds: Long)

/** Level n needs n*50 translations and n*15 hours watched before moving up; 10 is the ceiling. */
fun nextLevel(current: Int, translations: Long, seconds: Long): Int =
    if (current < 10 && translations >= current * 50L && seconds >= current * 54_000L) current + 1 else current

object LearnerStore {
    fun local(context: Context, userId: String): LearnerStats {
        val p = prefs(context)
        return LearnerStats(
            level = p.getInt("stat_level_$userId", 5),
            translations = p.getLong("stat_translations_$userId", 0L),
            seconds = p.getLong("stat_seconds_$userId", 0L)
        )
    }

    private fun saveLocal(context: Context, userId: String, stats: LearnerStats) {
        prefs(context).edit()
            .putInt("stat_level_$userId", stats.level)
            .putLong("stat_translations_$userId", stats.translations)
            .putLong("stat_seconds_$userId", stats.seconds)
            .apply()
    }

    private fun isCloudUser(userId: String) = userId.isNotEmpty() && userId != GUEST_ID && auth.currentUser != null

    /**
     * Totals are sent as increments, never as absolute values: a phone that has not synced yet
     * must not overwrite what the account already holds. Firestore queues writes while offline.
     */
    private fun push(userId: String, translations: Long = 0, seconds: Long = 0, level: Int? = null) {
        if (!isCloudUser(userId)) return
        val changes = mutableMapOf<String, Any?>(
            "email" to auth.currentUser?.email,
            "totalTranslationsRequested" to FieldValue.increment(translations),
            "learningSeconds" to FieldValue.increment(seconds),
            "accountStatus" to "active"
        )
        if (level != null) changes["fluencyLevel"] = level
        db.collection("users").document(userId).set(changes, SetOptions.merge())
    }

    /** For accounts that have no cloud profile yet, such as a guest who has just signed in. */
    fun createCloudProfile(context: Context, userId: String) {
        val stats = local(context, userId)
        push(userId, stats.translations, stats.seconds, stats.level)
    }

    /** Returns true when a cloud profile exists, null when the cloud could not be reached. */
    suspend fun syncFromCloud(context: Context, userId: String): Boolean? {
        if (!isCloudUser(userId)) return false
        return try {
            val doc = withTimeoutOrNull(8_000) { db.collection("users").document(userId).get().await() } ?: return null
            if (!doc.exists() || doc.getString("accountStatus") != "active") return false
            val here = local(context, userId)
            saveLocal(
                context, userId,
                LearnerStats(
                    level = doc.getLong("fluencyLevel")?.toInt() ?: here.level,
                    translations = maxOf(here.translations, doc.getLong("totalTranslationsRequested") ?: 0L),
                    seconds = maxOf(here.seconds, doc.getLong("learningSeconds") ?: 0L)
                )
            )
            true
        } catch (e: Exception) {
            null
        }
    }

    fun setLevel(context: Context, userId: String, level: Int) {
        saveLocal(context, userId, local(context, userId).copy(level = level))
        push(userId, level = level)
    }

    fun recordTranslation(context: Context, userId: String): LearnerStats {
        val before = local(context, userId)
        val total = before.translations + 1
        val after = before.copy(translations = total, level = nextLevel(before.level, total, before.seconds))
        saveLocal(context, userId, after)
        ActivityStore.markActive(context, userId)
        push(userId, translations = 1, level = after.level.takeIf { it != before.level })
        return after
    }

    fun addWatchTime(context: Context, userId: String, seconds: Long) {
        if (seconds <= 0) return
        val before = local(context, userId)
        val after = before.copy(seconds = before.seconds + seconds)
        saveLocal(context, userId, after)
        ActivityStore.addSeconds(context, userId, seconds)
        push(userId, seconds = seconds)
    }

    fun isSetupDone(context: Context, userId: String) = prefs(context).getBoolean("setup_done_$userId", false)
    fun setSetupDone(context: Context, userId: String) =
        prefs(context).edit().putBoolean("setup_done_$userId", true).apply()
}

// --------------------------------------------------------------------
// DAILY GOAL & STREAK
// --------------------------------------------------------------------

/** Consecutive active days ending today, or yesterday if today has not started yet. */
fun computeStreak(activeDays: Set<Long>, today: Long): Int {
    var day = if (today in activeDays) today else today - 1
    var streak = 0
    while (day in activeDays) {
        streak++
        day--
    }
    return streak
}

object ActivityStore {
    const val DAILY_GOAL_SECONDS = 15 * 60L
    private const val ACTIVE_AFTER_SECONDS = 60L

    fun activeDays(context: Context, userId: String): Set<Long> =
        prefs(context).getStringSet("active_days_$userId", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun markActive(context: Context, userId: String) {
        val days = activeDays(context, userId)
        val today = todayEpochDay()
        if (today in days) return
        prefs(context).edit().putStringSet("active_days_$userId", (days + today).map { it.toString() }.toSet()).apply()
    }

    fun secondsToday(context: Context, userId: String): Long {
        val p = prefs(context)
        return if (p.getLong("today_day_$userId", -1L) == todayEpochDay()) p.getLong("today_seconds_$userId", 0L) else 0L
    }

    fun addSeconds(context: Context, userId: String, seconds: Long) {
        val total = secondsToday(context, userId) + seconds
        prefs(context).edit()
            .putLong("today_day_$userId", todayEpochDay())
            .putLong("today_seconds_$userId", total)
            .apply()
        if (total >= ACTIVE_AFTER_SECONDS) markActive(context, userId)
    }

    fun streak(context: Context, userId: String) = computeStreak(activeDays(context, userId), todayEpochDay())
}

// --------------------------------------------------------------------
// PHRASEBOOK (spaced repetition)
// --------------------------------------------------------------------
data class Phrase(
    val id: String,
    val text: String,
    val insight: String,
    val source: String,
    val box: Int,
    val dueDay: Long
)

private val REVIEW_INTERVAL_DAYS = longArrayOf(0, 1, 3, 7, 14, 30)

/** A remembered phrase moves up a box and returns later; a forgotten one comes back tomorrow. */
fun reviewPhrase(phrase: Phrase, remembered: Boolean, today: Long): Phrase {
    val box = if (remembered) (phrase.box + 1).coerceAtMost(REVIEW_INTERVAL_DAYS.lastIndex) else 1
    return phrase.copy(box = box, dueDay = today + REVIEW_INTERVAL_DAYS[box])
}

fun encodePhrases(phrases: List<Phrase>): String = JSONArray().apply {
    phrases.forEach {
        put(
            JSONObject().put("id", it.id).put("text", it.text).put("insight", it.insight)
                .put("source", it.source).put("box", it.box).put("due", it.dueDay)
        )
    }
}.toString()

fun decodePhrases(json: String): List<Phrase> = try {
    val array = JSONArray(json)
    (0 until array.length()).map { array.getJSONObject(it) }.map {
        Phrase(
            it.getString("id"), it.getString("text"), it.optString("insight"),
            it.optString("source"), it.optInt("box"), it.optLong("due")
        )
    }
} catch (e: Exception) {
    emptyList()
}

object PhraseStore {
    fun load(context: Context, userId: String): List<Phrase> =
        decodePhrases(prefs(context).getString("phrases_$userId", "[]") ?: "[]")

    fun save(context: Context, userId: String, phrases: List<Phrase>) {
        prefs(context).edit().putString("phrases_$userId", encodePhrases(phrases)).apply()
    }

    fun contains(context: Context, userId: String, text: String) = load(context, userId).any { it.text == text.trim() }

    fun add(context: Context, userId: String, text: String, insight: String, source: String) {
        val clean = text.trim()
        val existing = load(context, userId)
        if (clean.isEmpty() || existing.any { it.text == clean }) return
        val phrase = Phrase(UUID.randomUUID().toString(), clean, insight, source, box = 0, dueDay = todayEpochDay())
        save(context, userId, listOf(phrase) + existing)
    }
}

// --------------------------------------------------------------------
// CONTINUE WATCHING
// --------------------------------------------------------------------
data class RecentVideo(val uri: String, val title: String, val positionMs: Long, val durationMs: Long) {
    val progress: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

object RecentStore {
    private const val MAX_ITEMS = 10

    fun load(context: Context, userId: String): List<RecentVideo> = try {
        val array = JSONArray(prefs(context).getString("recents_$userId", "[]"))
        (0 until array.length()).map { array.getJSONObject(it) }.map {
            RecentVideo(it.getString("uri"), it.optString("title", "Video"), it.optLong("pos"), it.optLong("dur"))
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(context: Context, userId: String, items: List<RecentVideo>) {
        val array = JSONArray()
        items.forEach {
            array.put(JSONObject().put("uri", it.uri).put("title", it.title).put("pos", it.positionMs).put("dur", it.durationMs))
        }
        prefs(context).edit().putString("recents_$userId", array.toString()).apply()
    }

    /** Only videos we hold lasting read access to are listed; others could not be reopened later. */
    fun record(context: Context, userId: String, uri: Uri, positionMs: Long, durationMs: Long) {
        if (context.contentResolver.persistedUriPermissions.none { it.uri == uri && it.isReadPermission }) return
        val item = RecentVideo(uri.toString(), displayName(context, uri), positionMs, durationMs)
        save(context, userId, (listOf(item) + load(context, userId).filter { it.uri != item.uri }).take(MAX_ITEMS))
    }

    fun remove(context: Context, userId: String, uri: String) =
        save(context, userId, load(context, userId).filter { it.uri != uri })
}

fun displayName(context: Context, uri: Uri): String {
    val name = try {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (e: Exception) {
        null
    }
    return (name ?: uri.lastPathSegment ?: "Video").substringBeforeLast('.')
}

fun canOpen(context: Context, uri: Uri): Boolean = try {
    context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
} catch (e: Exception) {
    false
}

// --------------------------------------------------------------------
// SUBTITLE FORMAT
// --------------------------------------------------------------------
fun subtitleMimeFor(head: String): String {
    val text = head.trimStart('\uFEFF', ' ', '\r', '\n')
    return when {
        text.startsWith("WEBVTT") -> "text/vtt"
        text.startsWith("[Script Info]", ignoreCase = true) -> "text/x-ssa"
        else -> "application/x-subrip"
    }
}

fun detectSubtitleMime(context: Context, uri: Uri): String = try {
    val buffer = ByteArray(256)
    val read = context.contentResolver.openInputStream(uri)?.use { it.read(buffer) } ?: 0
    subtitleMimeFor(String(buffer, 0, read.coerceAtLeast(0), Charsets.UTF_8))
} catch (e: Exception) {
    "application/x-subrip"
}
