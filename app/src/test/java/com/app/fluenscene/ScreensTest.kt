package com.app.fluenscene

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.media3.common.PlaybackException
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Drives the real screens and leaves a picture of each in build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-420dpi")
class ScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        compose.mainClock.autoAdvance = false
        FirebaseApp.initializeApp(context)
        GuestSession.start(context)
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { MaterialTheme(colorScheme = darkColorScheme(primary = FluenSceneGreenSolid), content = content) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun picture(name: String) {
        val file = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
        compose.runOnUiThread {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.mainClock.advanceTimeBy(500)
    }

    private fun saveTwoPhrases() {
        PhraseStore.add(context, GUEST_ID, "You had me at hello.", "He won her over with his very first word.", "Jerry Maguire")
        PhraseStore.add(context, GUEST_ID, "Break a leg!", "A friendly way to wish someone good luck.", "Practice film")
    }

    @Test
    fun loginOffersGuestMode() {
        GuestSession.end(context)
        var entered = false
        show { GoogleSignInScreen(onSignedIn = { entered = true }) }
        picture("login")
        tap("Continue without an account")
        assertTrue(entered)
        assertEquals(GUEST_ID, getUserIdFingerprint())
    }

    @Test
    fun setupDoesNotRequireAKey() {
        UserPreferences.saveRegion(context, GUEST_ID, "Kerala, India")
        var saved = false
        show { SetupRegionScreen(onRegionSaved = { saved = true }) }
        picture("setup")
        compose.onNodeWithText("Free AI").performClick()
        assertEquals(AiMode.GEMINI, AiEngine.mode(context, GUEST_ID))
        compose.onNodeWithText("Continue to Placement Test").performClick()
        assertTrue(saved)
    }

    @Test
    fun dashboardShowsProgress() {
        saveTwoPhrases()
        LearnerStore.addWatchTime(context, GUEST_ID, 8 * 60)
        LearnerStore.recordTranslation(context, GUEST_ID)
        show { HomeScreenDashboard({}, {}, {}, {}) }
        compose.onNodeWithText("8 of 15 minutes today").assertExists()
        compose.onNodeWithText("1 day streak").assertExists()
        compose.onNodeWithText("2 saved, 2 ready to review").assertExists()
        picture("dashboard")
    }

    @Test
    fun reviewingPhrasesReschedulesThem() {
        saveTwoPhrases()
        show { PhrasebookScreen {} }
        picture("phrasebook")
        tap("Review 2 now")
        tap("Show meaning")
        picture("review")
        tap("Remembered")
        tap("Show meaning")
        tap("Forgot")
        compose.onNodeWithText("You remembered 1 of 2.").assertExists()
        assertTrue(PhraseStore.load(context, GUEST_ID).all { it.dueDay == todayEpochDay() + 1 })
    }

    @Test
    fun quizStartsWithoutAKey() {
        show { AIQuizScreen {} }
        compose.onNodeWithText("Question 1 / 15").assertExists()
        picture("quiz")
    }

    /** Robolectric cannot run ExoPlayer's playback thread, so this covers the controls and not decoding. */
    @Test
    fun playerOpensWithItsControls() {
        show { VideoPlayerScreen(listOf(Uri.fromFile(File(context.cacheDir, "film.mp4"))), 0, onDismissPlayer = {}, userId = GUEST_ID) }
        compose.onNodeWithText("Load CC").assertExists()
        compose.onNodeWithText("CC: ON").assertExists()
        picture("player")
        assertTrue(playbackErrorMessage(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND).contains("moved or deleted"))
        assertTrue(playbackErrorMessage(PlaybackException.ERROR_CODE_DECODING_FAILED).contains("format"))
    }

    @Test
    fun settingsForAGuest() {
        show { SettingsScreen({}) }
        compose.onNodeWithText("Sign in to back up progress").assertExists()
        picture("settings")
    }

    @Test
    fun guestDataMovesIntoTheAccount() {
        saveTwoPhrases()
        LearnerStore.addWatchTime(context, GUEST_ID, 120)
        UserPreferences.saveApiKey(context, GUEST_ID, "gsk_test")
        PhraseStore.add(context, "abc", "Old phrase", "Kept", "")
        GuestSession.migrateTo(context, "abc")
        assertEquals(3, PhraseStore.load(context, "abc").size)
        assertEquals(120L, LearnerStore.local(context, "abc").seconds)
        assertEquals(1, ActivityStore.streak(context, "abc"))
        assertEquals("gsk_test", UserPreferences.getApiKey(context, "abc"))
        assertTrue(PhraseStore.load(context, GUEST_ID).isEmpty())
        assertFalse(GuestSession.isActive)
    }

    @Test
    fun oldApiKeyIsMovedOutOfTheBackedUpFile() {
        val old = context.getSharedPreferences("FluenScenePrefs", Context.MODE_PRIVATE)
        old.edit().putString("api_key_abc", "gsk_old").commit()
        assertEquals("gsk_old", UserPreferences.getApiKey(context, "abc"))
        assertFalse(old.contains("api_key_abc"))
        assertEquals("gsk_old", UserPreferences.getApiKey(context, "abc"))
    }
}
