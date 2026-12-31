package com.app.fluenscene

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AiEngineTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        FirebaseApp.initializeApp(context)
    }

    @Test
    fun ownKeyWinsAndAiIsOffUntilTheLearnerAgrees() {
        assertEquals(AiMode.OFF, AiEngine.mode(context, "a"))
        UserPreferences.setFreeAiOn(context, "a", true)
        assertEquals(AiMode.GEMINI, AiEngine.mode(context, "a"))
        assertEquals(AiMode.OFF, AiEngine.mode(context, "b"))
        UserPreferences.saveApiKey(context, "a", "gsk_" + "a".repeat(52))
        assertEquals(AiMode.GROQ, AiEngine.mode(context, "a"))
    }

    @Test
    fun dailyAllowanceRunsOut() {
        assertEquals(180 * 60, AiAllowance.subtitleSecondsLeft(context))
        AiAllowance.recordSubtitles(context, 100 * 60)
        assertEquals(80 * 60, AiAllowance.subtitleSecondsLeft(context))
        AiAllowance.recordSubtitles(context, 100 * 60)
        assertEquals(0, AiAllowance.subtitleSecondsLeft(context))

        UserPreferences.setFreeAiOn(context, "a", true)
        repeat(100) { AiAllowance.recordRequest(context) }
        assertThrows(AiLimitException::class.java) { runBlocking { AiEngine.chat(context, "a", "Hello") } }
    }

    @Test
    fun clockTimesAreRead() {
        assertEquals(67.4, parseClock("01:07.4")!!, 0.001)
        assertEquals(3723.0, parseClock("1:02:03")!!, 0.001)
        assertEquals(67.4, parseClock("67,4")!!, 0.001)
        assertNull(parseClock("soon"))
        assertNull(parseClock(""))
    }

    @Test
    fun badSubtitleTimesAreRepaired() {
        val json = """[
            {"start":"00:05.0","end":"00:09.0","text":"Second"},
            {"start":"00:01.0","end":"00:06.0","text":"First"},
            {"start":"00:10.0","end":"00:08.0","text":"Backwards"},
            {"start":"00:12.0","end":"00:13.0","text":" "},
            {"start":"99:00.0","end":"99:02.0","text":"Past the end"}
        ]"""
        val segments = parseSegments(json, 11.0)
        assertEquals(listOf("First", "Second", "Backwards"), segments.map { it.text })
        assertEquals(5.0, segments[0].endSec, 0.001)
        assertEquals(11.0, segments[2].endSec, 0.001)
        assertTrue(parseSegments("[]", 11.0).isEmpty())
        assertThrows(AiException::class.java) { parseSegments("not json", 11.0) }
    }

    @Test
    fun finishedPartsSurviveAStoppedRun() {
        val video = Uri.parse("file:///missing/film.mp4")
        UserPreferences.setFreeAiOn(context, "a", true)
        val hash = AutoSubtitleGenerator.getCachedSubtitleFile(context, video).nameWithoutExtension
        val parts = File(context.filesDir, "auto_subtitles/${hash}_gemini").apply { mkdirs() }
        File(parts, "0.json").writeText("""[{"start":1.5,"end":3.0,"text":"You had me at hello."}]""")
        val seen = mutableListOf<Int>()
        val result = runBlocking { AutoSubtitleGenerator.generate(context, video, "a", 60_000) { chunk, _ -> seen += chunk } }
        assertEquals(listOf(1), seen)
        assertTrue(result.isComplete)
        assertEquals("1\n00:00:01,500 --> 00:00:03,000\nYou had me at hello.\n\n", result.file!!.readText())
        assertFalse(parts.exists())
    }
}
