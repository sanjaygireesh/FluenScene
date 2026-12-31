package com.app.fluenscene

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale

// --------------------------------------------------------------------
// SHARED HELPERS
// --------------------------------------------------------------------
fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/** Reads English aloud with the phone's own voice, so it works offline and costs nothing. */
class Speaker(context: Context) {
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status -> onReady(status) }

    private fun onReady(status: Int) {
        ready = status == TextToSpeech.SUCCESS
    }

    /** Returns false when the phone has no usable English voice. */
    fun speak(text: String, slow: Boolean = false): Boolean {
        if (!ready) return false
        if (tts.setLanguage(Locale.US) < TextToSpeech.LANG_AVAILABLE) return false
        tts.setSpeechRate(if (slow) 0.6f else 0.95f)
        return tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "phrase") == TextToSpeech.SUCCESS
    }

    fun release() = tts.shutdown()
}

@Composable
fun rememberSpeaker(): (String, Boolean) -> Unit {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.release() } }
    return { text, slow ->
        if (!speaker.speak(text.replace('\n', ' '), slow)) {
            Toast.makeText(context, "No English voice is available on this phone yet.", Toast.LENGTH_SHORT).show()
        }
    }
}

/** Google's own review sheet. Play decides whether to show it, and nothing depends on the answer. */
suspend fun requestInAppReview(context: Context) {
    val activity = context.findActivity() ?: return
    try {
        val manager = ReviewManagerFactory.create(activity)
        val info = manager.requestReviewFlow().await()
        manager.launchReviewFlow(activity, info).await()
    } catch (e: Exception) {
        // Not available on this device; there is nothing for the learner to do about it.
    }
}

// --------------------------------------------------------------------
// DASHBOARD
// --------------------------------------------------------------------
private fun parseMovieRecs(json: String): List<MovieRec> = try {
    val array = JSONArray("[" + json.substringAfter("[").substringBeforeLast("]") + "]")
    (0 until array.length()).map { array.getJSONObject(it) }.map {
        MovieRec(it.optString("title", "Unknown"), it.optString("genre", "Movie"), it.optString("reason", "Great for learning."))
    }
} catch (e: Exception) {
    emptyList()
}

@Composable
fun HomeScreenDashboard(
    onSettingsClicked: () -> Unit,
    onOpenFileClicked: () -> Unit,
    onRecentClicked: (Uri) -> Unit,
    onPhrasebookClicked: () -> Unit
) {
    val context = LocalContext.current
    val userId = remember { getUserIdFingerprint() }
    val scope = rememberCoroutineScope()

    var stats by remember { mutableStateOf(LearnerStore.local(context, userId)) }
    val streak = remember { ActivityStore.streak(context, userId) }
    val secondsToday = remember { ActivityStore.secondsToday(context, userId) }
    var recents by remember { mutableStateOf(RecentStore.load(context, userId)) }
    val phrases = remember { PhraseStore.load(context, userId) }
    val dueCount = remember { phrases.count { it.dueDay <= todayEpochDay() } }

    val hasAi = remember { AiEngine.mode(context, userId) != AiMode.OFF }
    var movieRecs by remember { mutableStateOf<List<MovieRec>>(emptyList()) }
    var isLoadingRecs by remember { mutableStateOf(false) }
    var recsError by remember { mutableStateOf<String?>(null) }

    suspend fun loadRecs(forceNew: Boolean) {
        if (!hasAi || isLoadingRecs) return
        if (!forceNew) {
            val saved = parseMovieRecs(UserPreferences.getTodaysRecs(context, userId))
            if (saved.isNotEmpty()) {
                movieRecs = saved
                return
            }
        }
        isLoadingRecs = true
        recsError = null
        try {
            val genres = listOf("Sci-Fi", "Comedy", "Thriller", "Mystery", "Action", "Romance", "Animation").shuffled().take(2).joinToString(" and ")
            val prompt = """
                You are an expert ESL movie curriculum designer. The learner's English fluency is ${stats.level} out of 10.
                Recommend exactly 3 movies.

                RULES:
                1. NEVER recommend: The Shawshank Redemption, The Pursuit of Happyness, The Grand Budapest Hotel, Forrest Gump, The Intern.
                2. Focus on these genres for this request: $genres. (Seed: ${(1..10000).random()})
                3. Match vocabulary difficulty strictly to level ${stats.level}.

                Return strictly a raw JSON array of objects without markdown formatting.
                Format: [{"title": "Movie Name", "genre": "Genre", "reason": "Explain in one sentence why the vocabulary and speech speed fits this exact level."}]
            """.trimIndent()
            val answer = AiEngine.chat(context, userId, prompt)
            val parsed = parseMovieRecs(answer)
            if (parsed.isEmpty()) {
                recsError = "No picks came back. Tap refresh to try again."
            } else {
                movieRecs = parsed
                UserPreferences.saveTodaysRecs(context, userId, answer)
            }
        } catch (e: AiException) {
            recsError = e.message
        } finally {
            isLoadingRecs = false
        }
    }

    LaunchedEffect(userId) {
        if (UserPreferences.shouldShowRateUs(context, userId)) {
            UserPreferences.setShouldShowRateUs(context, userId, false)
            requestInAppReview(context)
        }
        if (LearnerStore.syncFromCloud(context, userId) == false) LearnerStore.createCloudProfile(context, userId)
        stats = LearnerStore.local(context, userId)
        loadRecs(forceNew = false)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF04140C))) {
        AmbientGreenGlow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("FluenScene", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = Comfortaa, maxLines = 1)
                    Text(
                        if (userId == GUEST_ID) "Guest" else auth.currentUser?.email ?: "Learner",
                        style = TextStyle(brush = FluenSceneGradient), fontSize = 14.sp, fontFamily = Jakarta,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onSettingsClicked, modifier = Modifier.background(Color(0xFF162A20), CircleShape)) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = FluenSceneGreenSolid, modifier = Modifier.size(24.dp))
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenFileClicked() },
                colors = CardDefaults.cardColors(containerColor = FluenSceneGreenSolid),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(modifier = Modifier.padding(24.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Open Video File", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 20.sp, fontFamily = Jakarta)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Pick a movie on your phone and tap any subtitle to learn it.", color = Color.Black.copy(alpha = 0.7f), fontSize = 13.sp, fontFamily = Jakarta)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = Color.Black, modifier = Modifier.size(28.dp))
                    }
                }
            }

            if (recents.isNotEmpty()) {
                SectionTitle("Continue Watching")
                LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recents, key = { it.uri }) { video ->
                        RecentVideoCard(video) {
                            scope.launch {
                                val uri = Uri.parse(video.uri)
                                if (withContext(Dispatchers.IO) { canOpen(context, uri) }) {
                                    onRecentClicked(uri)
                                } else {
                                    RecentStore.remove(context, userId, video.uri)
                                    recents = RecentStore.load(context, userId)
                                    Toast.makeText(context, "That video was moved or deleted.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }

            SectionTitle("Today")
            DailyGoalCard(secondsToday = secondsToday, streak = streak)
            Spacer(modifier = Modifier.height(16.dp))
            PhrasebookCard(total = phrases.size, due = dueCount, onClick = onPhrasebookClicked)

            SectionTitle("Your Progress")
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardStatCard(Modifier.weight(1f).fillMaxHeight(), "Fluency level", "${stats.level}/10", Icons.AutoMirrored.Filled.TrendingUp)
                DashboardStatCard(Modifier.weight(1f).fillMaxHeight(), "Hours learned", String.format(Locale.US, "%.1f", stats.seconds / 3600f), Icons.Filled.Timer)
                DashboardStatCard(Modifier.weight(1f).fillMaxHeight(), "Lines explained", stats.translations.toString(), Icons.Filled.Translate)
            }

            SectionTitle("AI Movie Picks for Level ${stats.level}") {
                if (hasAi) {
                    IconButton(onClick = { scope.launch { loadRecs(forceNew = true) } }, enabled = !isLoadingRecs) {
                        Icon(Icons.Filled.Refresh, contentDescription = "New picks", tint = FluenSceneGreenSolid)
                    }
                }
            }
            when {
                !hasAi -> EmptyNote("Turn on free AI in Settings to get movie picks and subtitle explanations.", "Open Settings", onSettingsClicked)
                isLoadingRecs -> Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FluenSceneGreenSolid, modifier = Modifier.size(32.dp))
                }
                recsError != null -> EmptyNote(recsError!!)
                else -> LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(movieRecs) { rec ->
                        Card(
                            modifier = Modifier.width(260.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1410)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF162A20))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(rec.title, color = FluenSceneGreenSolid, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = Jakarta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(rec.genre, color = Color.Gray, fontSize = 12.sp, fontFamily = Jakarta, modifier = Modifier.padding(bottom = 8.dp))
                                Text(rec.reason, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, fontFamily = Jakarta, lineHeight = 18.sp, minLines = 4, maxLines = 6, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp).heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = Comfortaa, modifier = Modifier.weight(1f))
        action()
    }
}

@Composable
private fun EmptyNote(text: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Column(modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(20.dp)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 19.sp, fontFamily = Jakarta, textAlign = TextAlign.Center)
        if (actionLabel != null) {
            TextButton(onClick = onAction) { Text(actionLabel, color = FluenSceneGreenSolid, fontWeight = FontWeight.Bold, fontFamily = Jakarta) }
        }
    }
}

@Composable
private fun RecentVideoCard(video: RecentVideo, onClick: () -> Unit) {
    Column(modifier = Modifier.width(200.dp).liquidGlass(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(16.dp)) {
        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(video.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${formatTime(video.positionMs)} of ${formatTime(video.durationMs)}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontFamily = Jakarta)
        Spacer(modifier = Modifier.height(10.dp))
        GlassProgressBar(video.progress)
    }
}

@Composable
fun GlassProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f))) {
        Box(modifier = Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(FluenSceneGradient))
    }
}

@Composable
private fun DailyGoalCard(secondsToday: Long, streak: Int) {
    val goalMinutes = ActivityStore.DAILY_GOAL_SECONDS / 60
    val minutes = secondsToday / 60
    val progress = (secondsToday.toFloat() / ActivityStore.DAILY_GOAL_SECONDS).coerceIn(0f, 1f)
    Row(modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(20.dp)).padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, style = stroke)
                if (progress > 0f) drawArc(FluenSceneGreenSolid, -90f, 360f * progress, false, style = stroke)
            }
            if (progress >= 1f) {
                Icon(Icons.Filled.Check, contentDescription = "Goal reached", tint = FluenSceneGreenSolid, modifier = Modifier.size(30.dp))
            } else {
                Text("$minutes", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, fontFamily = Jakarta)
            }
        }
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (progress >= 1f) "Daily goal reached" else "$minutes of $goalMinutes minutes today",
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = if (streak > 0) FluenSceneGreenSolid else Color.Gray, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when (streak) {
                        0 -> "Watch for a minute to start a streak"
                        1 -> "1 day streak"
                        else -> "$streak day streak"
                    },
                    color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, fontFamily = Jakarta
                )
            }
        }
    }
}

@Composable
private fun PhrasebookCard(total: Int, due: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Bookmarks, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("Phrasebook", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
            Text(
                when {
                    total == 0 -> "Save lines from movies to practise them here"
                    due == 0 -> "$total saved, nothing to review today"
                    else -> "$total saved, $due ready to review"
                },
                color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, fontFamily = Jakarta
            )
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
fun DashboardStatCard(modifier: Modifier, title: String, value: String, icon: ImageVector) {
    Column(modifier = modifier.liquidGlass(RoundedCornerShape(20.dp)).padding(16.dp)) {
        Icon(icon, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(value, color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp, fontFamily = Jakarta, maxLines = 1)
        Spacer(modifier = Modifier.height(4.dp))
        Text(title, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 16.sp, fontFamily = Jakarta)
    }
}

// --------------------------------------------------------------------
// PHRASEBOOK
// --------------------------------------------------------------------
@Composable
fun PhrasebookScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val userId = remember { getUserIdFingerprint() }
    val speak = rememberSpeaker()
    var phrases by remember { mutableStateOf(PhraseStore.load(context, userId)) }
    var reviewQueue by remember { mutableStateOf<List<Phrase>?>(null) }
    val today = remember { todayEpochDay() }
    val due = phrases.filter { it.dueDay <= today }

    fun update(changed: List<Phrase>) {
        phrases = changed
        PhraseStore.save(context, userId, changed)
    }

    BackHandler { if (reviewQueue != null) reviewQueue = null else onNavigateBack() }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF04140C))) {
        AmbientGreenGlow()
        Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (reviewQueue != null) reviewQueue = null else onNavigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(if (reviewQueue != null) "Review" else "Phrasebook", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = Comfortaa)
            }

            val queue = reviewQueue
            if (queue != null) {
                ReviewSession(
                    queue = queue,
                    speak = speak,
                    onAnswer = { phrase, remembered ->
                        val reviewed = reviewPhrase(phrase, remembered, today)
                        update(phrases.map { if (it.id == phrase.id) reviewed else it })
                        ActivityStore.markActive(context, userId)
                    },
                    onDone = { reviewQueue = null }
                )
            } else if (phrases.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Bookmarks, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("No phrases yet", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = Comfortaa)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("While you watch, tap a subtitle to see what it means, then tap Save.", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, lineHeight = 21.sp, fontFamily = Jakarta, textAlign = TextAlign.Center)
                }
            } else {
                if (due.isNotEmpty()) {
                    Button(
                        onClick = { reviewQueue = due.take(20) },
                        colors = ButtonDefaults.buttonColors(containerColor = FluenSceneGreenSolid),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp).height(52.dp)
                    ) {
                        Text("Review ${due.size.coerceAtMost(20)} now", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = Jakarta)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(phrases, key = { it.id }) { phrase ->
                        PhraseRow(phrase, speak, onDelete = { update(phrases.filter { it.id != phrase.id }) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PhraseRow(phrase: Phrase, speak: (String, Boolean) -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(18.dp)).clickable { expanded = !expanded }.padding(start = 18.dp, top = 8.dp, bottom = 14.dp, end = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(phrase.text, color = Color.White, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta, modifier = Modifier.weight(1f))
            IconButton(onClick = { speak(phrase.text, false) }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen", tint = FluenSceneGreenSolid)
            }
        }
        if (phrase.source.isNotBlank()) {
            Text(phrase.source, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontFamily = Jakarta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(phrase.insight, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 20.sp, fontFamily = Jakarta, modifier = Modifier.padding(end = 12.dp))
            TextButton(onClick = onDelete, contentPadding = PaddingValues(0.dp)) {
                Text("Remove", color = Color(0xFFFF6B6B), fontSize = 13.sp, fontFamily = Jakarta)
            }
        }
    }
}

@Composable
private fun ReviewSession(
    queue: List<Phrase>,
    speak: (String, Boolean) -> Unit,
    onAnswer: (Phrase, Boolean) -> Unit,
    onDone: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var remembered by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp)) {
        GlassProgressBar(index.toFloat() / queue.size)
        val phrase = queue.getOrNull(index)
        if (phrase == null) {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(20.dp))
                Text("Review finished", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = Comfortaa)
                Spacer(modifier = Modifier.height(8.dp))
                Text("You remembered $remembered of ${queue.size}.", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp, fontFamily = Jakarta)
                Spacer(modifier = Modifier.height(28.dp))
                Button(onClick = onDone, colors = ButtonDefaults.buttonColors(containerColor = FluenSceneGreenSolid), shape = RoundedCornerShape(16.dp)) {
                    Text("Back to phrasebook", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                }
            }
            return@Column
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 20.dp).liquidGlass(RoundedCornerShape(28.dp)).verticalScroll(rememberScrollState()).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("What does this mean?", color = FluenSceneGreenSolid, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
            Spacer(modifier = Modifier.height(20.dp))
            Text(phrase.text, color = Color.White, fontSize = 22.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            Row {
                TextButton(onClick = { speak(phrase.text, false) }) { Text("Listen", color = FluenSceneGreenSolid, fontFamily = Jakarta) }
                TextButton(onClick = { speak(phrase.text, true) }) { Text("Slowly", color = FluenSceneGreenSolid, fontFamily = Jakarta) }
            }
            if (revealed) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 16.dp))
                Text(phrase.insight, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, lineHeight = 22.sp, fontFamily = Jakarta)
            }
        }

        if (!revealed) {
            Button(
                onClick = { revealed = true },
                colors = ButtonDefaults.buttonColors(containerColor = FluenSceneGreenSolid),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("Show meaning", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = Jakarta) }
        } else {
            fun answer(knew: Boolean) {
                onAnswer(phrase, knew)
                if (knew) remembered++
                revealed = false
                index++
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { answer(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2924)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text("Forgot", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = Jakarta) }
                Button(
                    onClick = { answer(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = FluenSceneGreenSolid),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) { Text("Remembered", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = Jakarta) }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
