package com.app.fluenscene

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LearnerDataTest {
    private val phrase = Phrase("1", "Break a leg", "Good luck", "Film", box = 0, dueDay = 100)

    @Test
    fun streakCountsBackFromTodayOrYesterday() {
        assertEquals(0, computeStreak(emptySet(), 100))
        assertEquals(3, computeStreak(setOf(98, 99, 100), 100))
        assertEquals(2, computeStreak(setOf(98, 99), 100))
        assertEquals(0, computeStreak(setOf(97, 98), 100))
        assertEquals(1, computeStreak(setOf(97, 98, 100), 100))
    }

    @Test
    fun levelNeedsBothTranslationsAndTime() {
        assertEquals(5, nextLevel(5, 250, 269_999))
        assertEquals(5, nextLevel(5, 249, 270_000))
        assertEquals(6, nextLevel(5, 250, 270_000))
        assertEquals(10, nextLevel(10, 9_999, 9_999_999))
    }

    @Test
    fun reviewSpacesOutKnownPhrasesAndBringsBackForgottenOnes() {
        val once = reviewPhrase(phrase, remembered = true, today = 100)
        val twice = reviewPhrase(once, remembered = true, today = 101)
        assertEquals(101L, once.dueDay)
        assertEquals(104L, twice.dueDay)
        assertEquals(105L, reviewPhrase(twice, remembered = false, today = 104).dueDay)
        assertEquals(130L, reviewPhrase(phrase.copy(box = 5), remembered = true, today = 100).dueDay)
    }

    @Test
    fun phrasesSurviveSavingAndBadDataIsIgnored() {
        val tricky = phrase.copy(text = "\"Quotes\"\nand lines", insight = "\u0BA8\u0BB2\u0BCD\u0BB2")
        assertEquals(listOf(tricky), decodePhrases(encodePhrases(listOf(tricky))))
        assertTrue(decodePhrases("not json").isEmpty())
    }

    @Test
    fun subtitleFormatsAreRecognised() {
        assertEquals("text/vtt", subtitleMimeFor("\uFEFFWEBVTT\n\n00:01"))
        assertEquals("text/x-ssa", subtitleMimeFor("[Script Info]\nTitle"))
        assertEquals("application/x-subrip", subtitleMimeFor("1\n00:00:01,000 --> 00:00:02,000"))
    }

    @Test
    fun keysAndQuizzesAreChecked() {
        assertTrue(looksLikeGroqKey("gsk_" + "a".repeat(52)))
        assertFalse(looksLikeGroqKey("gsk_short"))
        assertFalse(looksLikeGroqKey("gsk_" + "a".repeat(20) + "\n"))
        fun quiz(answer: Int) = JSONArray().apply {
            repeat(15) { put(JSONObject().put("q", "Q").put("options", JSONArray(listOf("a", "b", "c", "d"))).put("ans", answer)) }
        }
        assertTrue(isValidQuiz(quiz(3)))
        assertFalse(isValidQuiz(quiz(4)))
        assertFalse(isValidQuiz(null))
    }
}
