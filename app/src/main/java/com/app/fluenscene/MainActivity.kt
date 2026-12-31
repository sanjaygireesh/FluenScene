@file:OptIn(ExperimentalMaterial3Api::class)
package com.app.fluenscene
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Vibrator
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.util.Rational
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.border
import androidx.compose.foundation.background


// --------------------------------------------------------------------
// UI COMPONENTS (FONTS, BRANDING & GLASS ENGINE)
// --------------------------------------------------------------------
val Cormorant = FontFamily(Font(R.font.cormorant))
val Cinzel = FontFamily(Font(R.font.cinzelb))
val Jakarta = FontFamily(Font(R.font.jakartan))
val Comfortaa = FontFamily(Font(R.font.comfortaa))
val Agrandir = FontFamily(Font(R.font.agrandirwl))

val FluenSceneGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF42F1B8), Color(0xFF2ADF8E), Color(0xFF00C93A)),
    start = Offset(0f, 0f),
    end = Offset(1000f, 1000f)
)
val FluenSceneGreenSolid = Color(0xFF2ADF8E)

enum class GlassShapeType { SPHERE, CUBE, CAPSULE }
data class GlassParticle(
    val type: GlassShapeType,
    val size: Float,
    val centerX: Float,
    val centerY: Float,
    val orbitPhaseX: Float,
    val orbitPhaseY: Float,
    val speedX: Float,
    val speedY: Float,
    val orbitRadiusX: Float,
    val orbitRadiusY: Float,
    val rotationSpeed: Float
)

// GLOBAL CONFIG & STATE
var isVideoPlayingGlobally = false
val auth by lazy { FirebaseAuth.getInstance() }
val db by lazy { FirebaseFirestore.getInstance() }

// SECURE FINGERPRINT
fun getUserIdFingerprint(): String {
    val email = auth.currentUser?.email ?: auth.currentUser?.uid ?: return if (GuestSession.isActive) GUEST_ID else ""
    val bytes = MessageDigest.getInstance("SHA-256").digest(email.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}

private val FluenSceneColors = darkColorScheme(
    primary = FluenSceneGreenSolid,
    onPrimary = Color.Black,
    background = Color(0xFF04140C),
    surface = Color(0xFF0B1410),
    onSurface = Color.White,
    surfaceContainer = Color(0xFF16211C)
)

class MainActivity : ComponentActivity() {
    private var incomingVideo by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installAppCheck()
        AiConfig.refresh()
        enableEdgeToEdge()

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

        GuestSession.restore(this)
        if (savedInstanceState == null) takeVideoFrom(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            // Lock the system font size so the UI doesn't break
            val currentDensity = LocalDensity.current
            val fontScaleLockedDensity = Density(
                density = currentDensity.density,
                fontScale = 1f
            )

            CompositionLocalProvider(LocalDensity provides fontScaleLockedDensity) {
                MaterialTheme(colorScheme = FluenSceneColors) {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0F0D))) {
                        FluenSceneApp(incomingVideo, onIncomingVideoOpened = { incomingVideo = null })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeVideoFrom(intent)
    }

    private fun takeVideoFrom(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) incomingVideo = intent.data
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoPlayingGlobally && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            try {
                enterPictureInPictureMode(params)
            } catch (e: IllegalStateException) {
                // Picture-in-picture is switched off or unsupported on this phone.
            }
        }
    }
}

data class LocalVideo(val uri: Uri, val name: String, val duration: String, val size: String, val folder: String, val id: Long)
data class MovieRec(val title: String, val genre: String, val reason: String)

val globalRegionsList = listOf(
    "Andhra Pradesh, India", "Arunachal Pradesh, India", "Assam, India", "Bihar, India",
    "Chhattisgarh, India", "Goa, India", "Gujarat, India", "Haryana, India",
    "Himachal Pradesh, India", "Jharkhand, India", "Karnataka, India", "Kerala, India",
    "Madhya Pradesh, India", "Maharashtra, India", "Manipur, India", "Meghalaya, India",
    "Mizoram, India", "Nagaland, India", "Odisha, India", "Punjab, India",
    "Rajasthan, India", "Sikkim, India", "Tamil Nadu, India", "Telangana, India",
    "Tripura, India", "Uttar Pradesh, India", "Uttarakhand, India", "West Bengal, India",
    "Delhi, India", "California, USA", "New York, USA", "London, UK", "Global / Neutral"
)

val dynamicVoicePrompts = listOf(
    "Describe a challenge you recently faced and how you overcame it.",
    "If you could travel anywhere in the world right now, where would it be and why?",
    "Explain a hobby or topic you are deeply passionate about.",
    "What is your favorite movie or book, and why does it resonate with you?",
    "How do you think artificial intelligence will change daily life in the next ten years?"
)

fun launchGroqConsole(context: Context) {
    val url = "https://console.groq.com/keys"
    try {
        val customTabsIntent = androidx.browser.customtabs.CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(context, Uri.parse(url))
    } catch (e: Exception) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}

@Composable
fun FreeAiCard(isOn: Boolean, onChange: (Boolean) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B1410), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF162A20), RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().toggleable(value = isOn, role = Role.Switch, onValueChange = onChange)
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Free AI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = Jakarta)
                Text("I am 18 or older. Turn on AI.", color = FluenSceneGreenSolid, fontSize = 13.sp, fontFamily = Jakarta, modifier = Modifier.padding(top = 4.dp))
            }
            Switch(
                checked = isOn, onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = FluenSceneGreenSolid, checkedThumbColor = Color.Black)
            )
        }
        Text(
            "Explains subtitles, picks movies and makes subtitles. No key or extra account needed.\n\nSubtitle lines, spoken test answers and video audio you choose to use with AI are sent to Google Gemini. Google may use them to improve its products, and people may review them.",
            color = Color.Gray, fontSize = 13.sp, lineHeight = 20.sp, fontFamily = Jakarta, modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
fun ApiKeySetupCard(apiKey: String, onKeyChange: (String) -> Unit, context: Context = LocalContext.current) {
    var isOpen by remember { mutableStateOf(apiKey.isNotBlank()) }
    if (!isOpen) {
        TextButton(onClick = { isOpen = true }) {
            Text("Advanced: use my own Groq key", color = Color.Gray, fontSize = 13.sp, fontFamily = Jakarta)
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B1410), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF162A20), RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Text(
            text = "Your Own Groq Key (Optional)",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            fontFamily = Jakarta
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "With your own key, AI runs on your Groq account instead of the free daily allowance:\n\n1. Tap the button below to open Groq.\n2. Sign in with Google.\n3. Tap 'Create API Key' and copy it.\n4. Paste it here.",
            color = Color.Gray,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontFamily = Jakarta
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { launchGroqConsole(context) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2924)),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Launch, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("1. Generate Key on Groq", color = Color.White, fontFamily = Jakarta)
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = apiKey,
            onValueChange = { onKeyChange(it.trim()) },
            label = { Text("2. Paste your gsk_... key here", color = Color.Gray) },
            textStyle = TextStyle(color = Color.White, fontFamily = Jakarta),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FluenSceneGreenSolid,
                unfocusedBorderColor = Color(0xFF1E2924)
            ),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (looksLikeGroqKey(apiKey)) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
        )

        // Checked against Groq as soon as a complete key is pasted.
        var keyStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
        LaunchedEffect(apiKey) {
            keyStatus = null
            if (apiKey.isBlank()) return@LaunchedEffect
            if (!looksLikeGroqKey(apiKey)) {
                delay(800)
                keyStatus = false to "A Groq key starts with gsk_ and is longer than this."
                return@LaunchedEffect
            }
            delay(600)
            keyStatus = try {
                GroqClient.checkKey(apiKey)
                true to "Key works. You're connected."
            } catch (e: AiException) {
                false to (e.message ?: "The key could not be checked.")
            }
        }
        keyStatus?.let { (works, message) ->
            Text(
                message, color = if (works) FluenSceneGreenSolid else Color(0xFFFFB4A9), fontSize = 13.sp, lineHeight = 18.sp,
                fontFamily = Jakarta, modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
fun AmbientGreenGlow() {
    val infiniteTransition = rememberInfiniteTransition(label = "ambientGlow")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.03f, targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowAlpha"
    )
    Box(modifier = Modifier.fillMaxSize().background(
        Brush.radialGradient(
            colors = listOf(FluenSceneGreenSolid.copy(alpha = alpha), Color.Transparent),
            radius = 1200f
        )
    ))
}

@Composable
fun FluenSceneApp(incomingVideo: Uri? = null, onIncomingVideoOpened: () -> Unit = {}) {
    val context = LocalContext.current
    var currentScreen by remember {
        mutableStateOf(if (getUserIdFingerprint().isEmpty()) "login" else "check_setup")
    }

    var isReturningUser by remember { mutableStateOf(false) }

    var activePlaylist by remember { mutableStateOf<List<Uri>?>(null) }
    var activeStartIndex by remember { mutableIntStateOf(0) }

    fun openVideo(uri: Uri) {
        activeStartIndex = 0
        activePlaylist = listOf(uri)
    }

    // Both can be opened from Settings once setup is finished; Back then returns home.
    BackHandler(
        enabled = currentScreen in listOf("login", "quiz") && LearnerStore.isSetupDone(context, getUserIdFingerprint())
    ) { currentScreen = "home" }

    when (currentScreen) {
        "login" -> GoogleSignInScreen(onSignedIn = { currentScreen = "check_setup" })
        "check_setup" -> {
            LaunchedEffect(Unit) {
                val userId = getUserIdFingerprint()
                if (userId.isEmpty()) {
                    currentScreen = "login"
                    return@LaunchedEffect
                }

                if (LearnerStore.isSetupDone(context, userId)) {
                    currentScreen = "home"
                    return@LaunchedEffect
                }

                val hasCloudProfile = LearnerStore.syncFromCloud(context, userId)
                val isConfigured = looksLikeGroqKey(UserPreferences.getApiKey(context, userId)) ||
                    UserPreferences.getSavedRegion(context, userId).isNotBlank()
                if (hasCloudProfile != false && isConfigured) {
                    // Set up on an earlier version of the app.
                    LearnerStore.setSetupDone(context, userId)
                    currentScreen = "home"
                } else {
                    isReturningUser = hasCloudProfile != false
                    currentScreen = "setup_region"
                }
            }

            val infiniteTransition = rememberInfiniteTransition(label = "infiniteGlow")
            val glowRadius by infiniteTransition.animateFloat(
                initialValue = 200f, targetValue = 400f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "glowRadius"
            )
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF030305)),
                contentAlignment = Alignment.Center
            ) {
                AmbientGreenGlow()
                Box(
                    modifier = Modifier.size(300.dp).background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                FluenSceneGreenSolid.copy(alpha = 0.2f),
                                Color.Transparent
                            ), radius = glowRadius
                        ),
                        shape = CircleShape
                    )
                )
                CircularProgressIndicator(color = FluenSceneGreenSolid)
            }
        }

        "setup_region" -> SetupRegionScreen(
            isReturningUser = isReturningUser,
            onRegionSaved = {
                if (isReturningUser) {
                    LearnerStore.setSetupDone(context, getUserIdFingerprint())
                    currentScreen = "home"
                } else {
                    currentScreen = "quiz"
                }
            }
        )
        "quiz" -> AIQuizScreen(onQuizFinished = { calculatedFluency ->
            val userId = getUserIdFingerprint()
            LearnerStore.setLevel(context, userId, calculatedFluency)
            LearnerStore.setSetupDone(context, userId)
            currentScreen = "home"
        })

        "phrasebook" -> PhrasebookScreen(onNavigateBack = { currentScreen = "home" })
        "settings" -> SettingsScreen(
            onNavigateBack = { currentScreen = "home" },
            onSignInRequested = { currentScreen = "login" },
            onRetakeTest = { currentScreen = "quiz" }
        )
        "home" -> {
            LaunchedEffect(incomingVideo) {
                if (incomingVideo != null) {
                    openVideo(incomingVideo)
                    onIncomingVideoOpened()
                }
            }

            val videoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    // Lasting access is what lets "Continue Watching" reopen the file later.
                    try {
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (e: SecurityException) {
                    }
                    openVideo(uri)
                }
            }

            if (activePlaylist == null) {
                HomeScreenDashboard(
                    onSettingsClicked = { currentScreen = "settings" },
                    onOpenFileClicked = { videoPickerLauncher.launch(arrayOf("video/*")) },
                    onRecentClicked = { openVideo(it) },
                    onPhrasebookClicked = { currentScreen = "phrasebook" }
                )
            } else {
                BackHandler { activePlaylist = null }
                // A new file opened from outside gets a fresh player.
                key(activePlaylist) {
                    VideoPlayerScreen(
                        playlist = activePlaylist!!,
                        startIndex = activeStartIndex,
                        onDismissPlayer = { activePlaylist = null },
                        userId = getUserIdFingerprint()
                    )
                }
            }
        }
    }
    }
/** Null means the learner closed the account picker, which needs no message. */
fun signInMessage(error: Exception?): String? = when {
    error is ApiException && error.statusCode == GoogleSignInStatusCodes.SIGN_IN_CANCELLED -> null
    error is ApiException && error.statusCode == CommonStatusCodes.CANCELED -> null
    error is FirebaseNetworkException ||
        (error is ApiException && error.statusCode == CommonStatusCodes.NETWORK_ERROR) ->
        "No internet connection. Check it and try again."
    error is ApiException -> "Google sign-in failed (code ${error.statusCode}). Update Google Play services and try again."
    else -> "Sign-in did not finish. Try again."
}

@Composable
fun GoogleSignInScreen(onSignedIn: () -> Unit) {
    val context = LocalContext.current
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }

    fun fail(message: String?) {
        isSigningIn = false
        signInError = message
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
            val credential = GoogleAuthProvider.getCredential(account.idToken, null)
            auth.signInWithCredential(credential).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    GuestSession.migrateTo(context, getUserIdFingerprint())
                    onSignedIn()
                } else {
                    fail(signInMessage(task.exception))
                }
            }
        } catch (e: ApiException) {
            fail(signInMessage(e))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "LoginTransition")
    val lineAlpha by infiniteTransition.animateFloat(
        initialValue = 0.1f, targetValue = 0.6f,
        animationSpec = infiniteRepeatable(animation = tween(2500, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "LineAlpha"
    )
    val time by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(animation = tween(100000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "Time"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.05f, targetValue = 0.15f,
        animationSpec = infiniteRepeatable(animation = tween(3000, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "GlowPulse"
    )

    val stars = remember {
        List(50) {
            floatArrayOf(
                Random.nextFloat(),
                Random.nextFloat(),
                Random.nextFloat() * 3f + 1f,
                Random.nextFloat() * 0.5f + 0.2f,
                Random.nextFloat() * 0.5f + 0.1f,
                Random.nextFloat() * (2 * Math.PI).toFloat()
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF060D0A))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topPath1 = Path().apply {
                moveTo(w * 0.4f, 0f)
                quadraticBezierTo(w * 0.8f, h * 0.15f, w, h * 0.25f)
            }
            val topPath2 = Path().apply {
                moveTo(w * 0.6f, 0f)
                quadraticBezierTo(w * 0.9f, h * 0.1f, w, h * 0.15f)
            }
            drawPath(topPath1, Brush.linearGradient(listOf(Color.Transparent, FluenSceneGreenSolid.copy(alpha = lineAlpha))), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(topPath2, Brush.linearGradient(listOf(Color.Transparent, FluenSceneGreenSolid.copy(alpha = lineAlpha * 0.6f))), style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))

            val bottomPath1 = Path().apply {
                moveTo(0f, h * 0.8f)
                quadraticBezierTo(w * 0.2f, h * 0.9f, w * 0.4f, h)
            }
            drawPath(bottomPath1, Brush.linearGradient(listOf(FluenSceneGreenSolid.copy(alpha = lineAlpha), Color.Transparent)), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

            stars.forEach { star ->
                val startX = star[0] * w
                val startY = star[1] * h
                val r = star[2]
                val baseAlpha = star[3]
                val speedY = star[4]
                val phase = star[5]

                val currentY = (startY - (time * speedY * 15f)) % h
                val actualY = if (currentY < 0) currentY + h else currentY

                val alphaPulse = (sin(time * 0.05f + phase) * 0.4f + 0.6f)
                val finalAlpha = (baseAlpha * alphaPulse).coerceIn(0.1f, 1f)

                drawCircle(color = FluenSceneGreenSolid.copy(alpha = finalAlpha), radius = r, center = Offset(startX, actualY))
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(500.dp)
                .background(Brush.radialGradient(listOf(FluenSceneGreenSolid.copy(alpha = glowPulse), Color.Transparent)), CircleShape)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "FluenScene",
                style = TextStyle(brush = FluenSceneGradient),
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                fontFamily = Agrandir,
                letterSpacing = 1.sp,
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Master English through Cinema", color = Color.Gray, fontFamily = Jakarta, fontSize = 18.sp)

            Spacer(modifier = Modifier.height(48.dp))

            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureCard(modifier = Modifier.weight(1f).fillMaxHeight(), icon = Icons.Filled.Movie, title = "Learn Naturally", desc = "Real talk from real movies")
                FeatureCard(modifier = Modifier.weight(1f).fillMaxHeight(), icon = Icons.Filled.ChatBubble, title = "Build Fluency", desc = "Improve listening, speaking & more")
                FeatureCard(modifier = Modifier.weight(1f).fillMaxHeight(), icon = Icons.Filled.Star, title = "Track Progress", desc = "Personalized insights that motivate")
            }

            Spacer(modifier = Modifier.height(40.dp))

            signInError?.let { message ->
                Text(
                    message, color = Color(0xFFFFB4A9), fontSize = 14.sp, lineHeight = 20.sp, fontFamily = Jakarta, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.9f).padding(bottom = 16.dp)
                )
            }

            Button(
                enabled = !isSigningIn,
                onClick = {
                    isSigningIn = true
                    signInError = null
                    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestIdToken("232965060388-ltj3mp9q0pgqjc1lhq7j88rfl3d64f6e.apps.googleusercontent.com")
                        .requestEmail()
                        .build()
                    val googleSignInClient = GoogleSignIn.getClient(context, gso)
                    launcher.launch(googleSignInClient.signInIntent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                modifier = Modifier.fillMaxWidth(0.9f).height(60.dp).background(FluenSceneGradient, RoundedCornerShape(30.dp))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    if (isSigningIn) {
                        CircularProgressIndicator(color = Color.Black, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                    } else {
                        Box(modifier = Modifier.size(28.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            Text("G", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 18.sp, fontFamily = Jakarta)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(if (isSigningIn) "Signing in..." else "Sign in with Google", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = Jakarta, fontSize = 18.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                enabled = !isSigningIn,
                onClick = {
                    GuestSession.start(context)
                    onSignedIn()
                }
            ) {
                Text("Continue without an account", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
            }

            Spacer(modifier = Modifier.height(24.dp))

            val privacyUrl = "https://sanjaygireesh.github.io/fluenscene-privacy/"
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl))
                        context.startActivity(intent)
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = "Privacy Shield", tint = Color.Gray, modifier = Modifier.size(18.dp).offset(y = 2.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("We respect your privacy.", color = Color.Gray, fontSize = 13.sp, fontFamily = Jakarta)
                    Spacer(modifier = Modifier.height(4.dp))
                    val annotatedStr = buildAnnotatedString {
                        append("By continuing, you agree to our ")
                        withStyle(style = SpanStyle(color = FluenSceneGreenSolid)) {
                            append("Terms & Privacy Policy.")
                        }
                    }
                    Text(annotatedStr, color = Color.Gray, fontSize = 13.sp, fontFamily = Jakarta)
                }
            }
        }
    }
}
@Composable
fun FeatureCard(modifier: Modifier, icon: ImageVector, title: String, desc: String) {
    // Replaced solid background and standard border with liquidGlass
    Column(
        modifier = modifier
            .liquidGlass(RoundedCornerShape(20.dp))
            .padding(vertical = 24.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Icon(icon, contentDescription = title, tint = FluenSceneGreenSolid, modifier = Modifier.size(36.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text(desc, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontFamily = Jakarta, textAlign = TextAlign.Center, lineHeight = 18.sp)
    }
}

@Composable
fun SetupRegionScreen(isReturningUser: Boolean = false, onRegionSaved: () -> Unit) {
    val context = LocalContext.current
    val userId = remember { getUserIdFingerprint() }
    var regionText by remember(userId) { mutableStateOf(UserPreferences.getSavedRegion(context, userId)) }
    val canContinue = regionText.isNotBlank()
    var expanded by remember(userId) { mutableStateOf(false) }
    var isFreeAiOn by remember(userId) { mutableStateOf(UserPreferences.isFreeAiOn(context, userId)) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A))) {
        AmbientGreenGlow()
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Welcome to FluenScene",
                style = TextStyle(brush = FluenSceneGradient),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = Comfortaa,
                lineHeight = 38.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("Select your region to personalize your AI tutor.", color = Color.Gray, textAlign = TextAlign.Center, fontFamily = Jakarta)
            Spacer(modifier = Modifier.height(32.dp))

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { isExpanded -> expanded = isExpanded }
            ) {
                OutlinedTextField(
                    value = regionText,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Your state or country") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = Color.White,
                        disabledBorderColor = FluenSceneGreenSolid,
                        disabledLabelColor = Color.Gray,
                        disabledTrailingIconColor = Color.White
                    ),
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth().clickable { expanded = true }
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(Color(0xFF1E2924))
                ) {
                    globalRegionsList.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option, color = Color.White) },
                            onClick = { regionText = option; expanded = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            FreeAiCard(isFreeAiOn) {
                isFreeAiOn = it
                UserPreferences.setFreeAiOn(context, userId, it)
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    val finalRegion = if (regionText.isNotBlank()) regionText else "Global / Neutral"
                    UserPreferences.saveRegion(context, userId, finalRegion)
                    onRegionSaved()
                },
                enabled = canContinue,
                modifier = Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(12.dp)).background(if (canContinue) FluenSceneGradient else Brush.linearGradient(listOf(Color(0xFF121212), Color(0xFF121212)))),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Text(
                    text = if (isReturningUser) "Restore Account & Continue" else "Continue to Placement Test",
                    color = if (canContinue) Color.Black else Color.DarkGray,
                    fontWeight = FontWeight.Bold,
                    fontFamily = Jakarta,
                    letterSpacing = 1.sp
                )
            }

            if (canContinue && !isFreeAiOn) {
                Text(
                    "You can turn on AI later in Settings. Until then videos and subtitles play, but AI explanations stay off.",
                    color = Color.Gray, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, fontFamily = Jakarta,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

suspend fun generateDynamicQuiz(context: Context, userId: String): JSONArray? {
    val system = """
            You are a strict English Language Placement Examiner.
            Generate EXACTLY 15 multiple-choice questions testing Grammar, Vocabulary, and Natural Phrasing.
            
            RULES:
            1. EVERY question MUST have exactly ONE correct answer and 3 realistic distractors.
            2. NEVER ask conversational, subjective, or personal questions (e.g., "What is your name?", "What time is it?", "How are you?").
            3. NO True/False or Yes/No questions.
            4. Progression:
               - Q1 to Q5: Easy (Basic tense, simple vocabulary)
               - Q6 to Q10: Intermediate (Phrasal verbs, idioms, prepositions)
               - Q11 to Q15: Advanced (Inference, subtle grammar, nuance)
            
            OUTPUT FORMAT:
            Return ONLY a raw JSON array:
            [{"q": "Question text...", "options": ["Option A", "Option B", "Option C", "Option D"], "ans": 0}]
            'ans' is the 0-based index of the correct answer.
    """.trimIndent()
    return try {
        // Lower temperature = more consistent, factual questions
        val content = AiEngine.chat(context, userId, "Generate the 15 placement questions now.", system, temperature = 0.2)
        JSONArray("[" + content.substringAfter("[").substringBeforeLast("]") + "]")
    } catch (e: AiException) {
        null
    } catch (e: JSONException) {
        null
    }
}

@Composable
fun AIQuizScreen(onQuizFinished: (Int) -> Unit) {
    val context = LocalContext.current
    var questions by remember { mutableStateOf<JSONArray?>(null) }
    var currentQuestionIndex by remember { mutableIntStateOf(0) }
    var correctAnswers by remember { mutableIntStateOf(0) }

    var isProcessingQuiz by remember { mutableStateOf(false) }
    var isVoiceStage by remember { mutableStateOf(false) }
    var mcqScore by remember { mutableStateOf(5) }

    var showResultDialog by remember { mutableStateOf(false) }
    var finalCalculatedScore by remember { mutableIntStateOf(5) }
    var voiceFeedback by remember { mutableStateOf("") }
    var showAudioDisclosure by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val selectedVoicePrompt by remember { mutableStateOf(dynamicVoicePrompts.random()) }
    val userId = remember { getUserIdFingerprint() }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            isProcessingQuiz = true

            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val prompt = "You are an expert English speech evaluator. Prompt asked: '$selectedVoicePrompt'. User spoke: '$spokenText'. Evaluate their fluency, grammar, and vocabulary strictly on a 1-10 scale. Return ONLY a JSON object: {\"score\": <integer 1-10>, \"feedback\": \"<1 concise sentence providing specific feedback on their phrasing>\"}. Return ONLY raw JSON without markdown."
                    val evaluationResponse = AiEngine.chat(context, userId, prompt)

                    val cleanJson = evaluationResponse.substringAfter("{").substringBeforeLast("}")
                    val jsonObj = JSONObject("{$cleanJson}")

                    val voiceScore = jsonObj.optInt("score", mcqScore)
                    val feedbackText = jsonObj.optString("feedback", "Good effort on the spoken segment.")

                    finalCalculatedScore = ((mcqScore + voiceScore) / 2.0).roundToInt().coerceIn(1, 10)
                    voiceFeedback = feedbackText
                } catch (e: Exception) {
                    finalCalculatedScore = mcqScore
                    voiceFeedback = "Your spoken answer could not be scored, so this level uses the written test only."
                }
                withContext(Dispatchers.Main) {
                    isProcessingQuiz = false
                    showResultDialog = true
                }
            }
        } else {
            finalCalculatedScore = mcqScore
            voiceFeedback = "Voice test skipped."
            showResultDialog = true
        }
    }

    fun finishWithoutVoice(reason: String) {
        finalCalculatedScore = mcqScore
        voiceFeedback = reason
        showResultDialog = true
    }

    fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Please speak now...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            finishWithoutVoice("This phone has no speech recognition, so this level uses the written test only.")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) startListening() else finishWithoutVoice("Voice test skipped (Permission denied).")
    }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            val dynamicQ = if (AiEngine.mode(context, userId) != AiMode.OFF) {
                // The built-in questions take over if the AI is slow.
                withTimeoutOrNull(25_000) { generateDynamicQuiz(context, userId) }
            } else null
            if (isValidQuiz(dynamicQ)) {
                questions = dynamicQ
            } else {
                val staticQuizJson = """
[
  {"q": "Choose the correct word: 'I ____ to the store yesterday.'", "options": ["go", "goes", "went", "going"], "ans": 2},
  {"q": "Which sentence sounds the most natural?", "options": ["I am having 20 years old.", "I have 20 years.", "I am 20 years old.", "My age is 20 years."], "ans": 2},
  {"q": "What does 'Break the ice' mean in a conversation?", "options": ["Destroy something cold", "Make people feel more comfortable", "Start an argument", "Leave the room suddenly"], "ans": 1},
  {"q": "Friend: 'I totally bombed my job interview.' What is the best response?", "options": ["Congratulations!", "That's terrible, I'm sorry.", "Did you use a real bomb?", "You are a bomb."], "ans": 1},
  {"q": "If a movie character says 'I'm gonna head out', what are they doing?", "options": ["Going to sleep", "Putting on a hat", "Leaving the current location", "Becoming the boss"], "ans": 2},
  {"q": "Choose the best fit: 'The committee ______ the proposal after hours of discussion.'", "options": ["rejected", "rejectedly", "rejection", "rejecting"], "ans": 0},
  {"q": "What is the difference between 'You must finish' and 'You should finish'?", "options": ["Must is advice, Should is an order", "Must is an order, Should is advice", "They mean the exact same thing", "Must means it is optional"], "ans": 1},
  {"q": "If someone says 'That is out of the question', they mean:", "options": ["They didn't hear the question", "It is impossible or not allowed", "The test is over", "They agree with you completely"], "ans": 1},
  {"q": "Which is grammatically correct?", "options": ["I look forward to hear from you.", "I look forward hearing from you.", "I look forward to hearing from you.", "I look forward hear from you."], "ans": 2},
  {"q": "Sarah smiled politely although she disagreed. What does this imply?", "options": ["She was hiding her true feelings.", "She thought the disagreement was funny.", "She changed her mind.", "She was confused."], "ans": 0},
  {"q": "Which word is closest in meaning to 'Meticulous'?", "options": ["Careless", "Precise", "Fast", "Ordinary"], "ans": 1},
  {"q": "What does 'Hit the nail on the head' mean?", "options": ["Miss the point", "Hurt someone accidentally", "Be exactly correct about a situation", "Work very hard"], "ans": 2},
  {"q": "Choose the correct phrasing: 'He is ______ dedicated employee in the company.'", "options": ["the most", "more", "the more", "most"], "ans": 0},
  {"q": "If a situation is described as a 'Catch-22', it is:", "options": ["A fun game to play", "An easy problem to solve", "A paradox where you cannot escape", "A situation involving 22 people"], "ans": 2},
  {"q": "Choose the best word: 'The scientist's explanation was so ______ that even children could understand it.'", "options": ["Complex", "Obscure", "Lucid", "Ambiguous"], "ans": 2}
]
""".trimIndent()
                questions = JSONArray(staticQuizJson)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)), contentAlignment = Alignment.Center) {
        AmbientGreenGlow()

        Column(modifier = Modifier.fillMaxWidth().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp)) {
            if (questions == null) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = FluenSceneGreenSolid)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Preparing your placement test...", color = Color.White, fontFamily = Jakarta)
                }
            } else if (!isVoiceStage && questions != null && currentQuestionIndex < questions!!.length()) {
                val qObj = questions!!.getJSONObject(currentQuestionIndex)
                val options = qObj.getJSONArray("options")
                val correctIdx = qObj.getInt("ans")

                val phaseTitle = when (currentQuestionIndex) {
                    in 0..4 -> "Part 1: Everyday English"
                    in 5..9 -> "Part 2: Idioms & Expressions"
                    else -> "Part 3: Fluency & Comprehension"
                }

                Text(phaseTitle, style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontFamily = Comfortaa)
                Text("Question ${currentQuestionIndex + 1} / 15", color = Color.Gray, fontFamily = Jakarta)
                Spacer(modifier = Modifier.height(12.dp))
                GlassProgressBar(currentQuestionIndex / 15f)
                Spacer(modifier = Modifier.height(16.dp))
                Text(qObj.getString("q"), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                Spacer(modifier = Modifier.height(32.dp))

                for (i in 0 until options.length()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            .liquidGlass(RoundedCornerShape(16.dp))
                            .clickable(!isProcessingQuiz) {
                                if (i == correctIdx) correctAnswers++
                                if (currentQuestionIndex < questions!!.length() - 1) {
                                    currentQuestionIndex++
                                } else {
                                    isProcessingQuiz = true
                                    mcqScore = ((correctAnswers.toFloat() / 15f) * 9f + 1f).roundToInt()
                                    isProcessingQuiz = false
                                    isVoiceStage = true
                                }
                            }.padding(20.dp)
                    ) {
                        Text(options.getString(i), color = Color.White, fontFamily = Jakarta)
                    }
                }
            } else if (isVoiceStage) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Final Phase: Spontaneous Speaking", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontSize = 20.sp, fontFamily = Comfortaa)
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Please answer the following prompt verbally.", color = Color.Gray, textAlign = TextAlign.Center, fontFamily = Jakarta)
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Prompt: $selectedVoicePrompt", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontFamily = Jakarta)
                    Spacer(modifier = Modifier.height(48.dp))

                    if (isProcessingQuiz) {
                        CircularProgressIndicator(color = FluenSceneGreenSolid)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Scoring your answer...", color = Color.Gray, fontFamily = Jakarta)
                    } else {
                        Button(
                            onClick = {
                                val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                                if (permission == PackageManager.PERMISSION_GRANTED) {
                                    startListening()
                                } else {
                                    showAudioDisclosure = true // Trigger Dialog First
                                }
                            },
                            modifier = Modifier.size(100.dp).background(FluenSceneGradient, CircleShape),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.Black),
                            contentPadding = PaddingValues()
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = "Speak", modifier = Modifier.size(48.dp), tint = Color.Black)
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        TextButton(onClick = { finishWithoutVoice("Voice test skipped.") }) {
                            Text("Skip speaking", color = Color.Gray, fontFamily = Jakarta)
                        }

                        // The Prominent Disclosure Dialog for Audio
                        if (showAudioDisclosure) {
                            AlertDialog(
                                onDismissRequest = { showAudioDisclosure = false },
                                title = { Text("Microphone Access Required", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontFamily = Comfortaa) },
                                text = {
                                    Text("FluenScene requires access to your microphone to listen to your voice and analyze your conversational English fluency during the AI Placement Test. This audio is processed securely to calculate your score and is not permanently stored or shared.", color = Color.White, fontFamily = Jakarta)
                                },
                                containerColor = Color(0xFF1E2924),
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            showAudioDisclosure = false
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                        modifier = Modifier.background(FluenSceneGradient, RoundedCornerShape(8.dp))
                                    ) { Text("I Agree", color = Color.Black, fontFamily = Jakarta, fontWeight = FontWeight.Bold) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showAudioDisclosure = false }) {
                                        Text("Deny", color = Color.Gray, fontFamily = Jakarta)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showResultDialog) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("Placement Test Complete", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontFamily = Comfortaa) },
                text = {
                    Column {
                        Text("Your calculated English Fluency Level is:\n\n$finalCalculatedScore / 10\n", color = Color.White, fontSize = 16.sp, fontFamily = Jakarta)
                        if (voiceFeedback.isNotBlank()) {
                            Text("AI Voice Feedback: ", color = FluenSceneGreenSolid, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                            Text(voiceFeedback, color = Color.LightGray, fontSize = 14.sp, fontFamily = Jakarta, modifier = Modifier.padding(bottom = 16.dp))
                        }
                        Text("FluenScene AI will now adapt its vocabulary strictly to your level.", color = Color.Gray, fontSize = 13.sp, fontFamily = Jakarta)
                    }
                },
                containerColor = Color(0xFF1E2924),
                confirmButton = {
                    Button(
                        onClick = {
                            showResultDialog = false
                            onQuizFinished(finalCalculatedScore)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(),
                        modifier = Modifier.background(FluenSceneGradient, RoundedCornerShape(8.dp))
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text("Start Learning", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun SettingsScreen(onNavigateBack: () -> Unit, onSignInRequested: () -> Unit = {}, onRetakeTest: () -> Unit = {}) {
    val context = LocalContext.current
    val userId = remember { getUserIdFingerprint() }

    var expanded by remember(userId) { mutableStateOf(false) }
    var regionText by remember(userId) { mutableStateOf(UserPreferences.getUserRegion(context, userId)) }
    val initialRegion = remember(userId) { UserPreferences.getUserRegion(context, userId) }

    val isGuest = userId == GUEST_ID
    var cloudFluency by remember(userId) { mutableIntStateOf(LearnerStore.local(context, userId).level) }
    var isFreeAiOn by remember(userId) { mutableStateOf(UserPreferences.isFreeAiOn(context, userId)) }
    var apiKeyInput by remember(userId) { mutableStateOf(UserPreferences.getApiKey(context, userId)) }

    var showDeleteDialog by remember(userId) { mutableStateOf(false) }
    var showUnsavedWarning by remember(userId) { mutableStateOf(false) }
    var isDeleting by remember(userId) { mutableStateOf(false) }
    var deleteError by remember(userId) { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken("232965060388-ltj3mp9q0pgqjc1lhq7j88rfl3d64f6e.apps.googleusercontent.com")
        .requestEmail()
        .build()
    val googleSignInClient = GoogleSignIn.getClient(context, gso)

    LaunchedEffect(userId) {
        LearnerStore.syncFromCloud(context, userId)
        cloudFluency = LearnerStore.local(context, userId).level
    }

    val handleBackPress = {
        if (regionText != initialRegion) {
            showUnsavedWarning = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler { handleBackPress() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = Color.White, fontFamily = Comfortaa) },
                navigationIcon = {
                    IconButton(onClick = { handleBackPress() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                modifier = Modifier.background(Color(0xFF0A0A0A))
            )
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A))) {
            AmbientGreenGlow()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp)
                    .systemBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("Account Status", style = TextStyle(brush = FluenSceneGradient), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp), fontFamily = Comfortaa)

                if (isGuest) {
                    Text("You're using FluenScene without an account. Your progress is only on this phone.", color = Color.White, fontSize = 15.sp, lineHeight = 22.sp, fontFamily = Jakarta)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onSignInRequested, colors = ButtonDefaults.buttonColors(containerColor = FluenSceneGreenSolid), shape = RoundedCornerShape(12.dp)) {
                        Text("Sign in to back up progress", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                    }
                } else {
                    Text(auth.currentUser?.email ?: "Signed in", color = Color.White, fontSize = 16.sp, fontFamily = Jakarta)
                }

                Spacer(modifier = Modifier.height(40.dp))

                FreeAiCard(isFreeAiOn) {
                    isFreeAiOn = it
                    UserPreferences.setFreeAiOn(context, userId, it)
                }
                Spacer(modifier = Modifier.height(12.dp))
                ApiKeySetupCard(
                    apiKey = apiKeyInput,
                    onKeyChange = {
                        apiKeyInput = it
                        UserPreferences.saveApiKey(context, userId, it)
                    },
                    context = context
                )

                Spacer(modifier = Modifier.height(40.dp))

                Text("Cultural Localization", style = TextStyle(brush = FluenSceneGradient), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp), fontFamily = Comfortaa)

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { isExpanded -> expanded = isExpanded }
                ) {
                    OutlinedTextField(
                        value = regionText,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Your state or country", color = Color.Gray) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = Color.White,
                            disabledBorderColor = FluenSceneGreenSolid,
                            disabledLabelColor = Color.Gray,
                            disabledTrailingIconColor = Color.White
                        ),
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth().clickable { expanded = true }
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(Color(0xFF1E2924))
                    ) {
                        globalRegionsList.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option, color = Color.White, fontFamily = Jakarta) },
                                onClick = { regionText = option; expanded = false }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                Text("AI Assigned Fluency Level", style = TextStyle(brush = FluenSceneGradient), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp), fontFamily = Comfortaa)
                Text("Level: $cloudFluency / 10", color = Color.White, fontSize = 18.sp, fontFamily = Jakarta)
                Text("Rises as you watch more and look up more lines.", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp), fontFamily = Jakarta)
                TextButton(onClick = onRetakeTest, contentPadding = PaddingValues(0.dp)) {
                    Text("Retake the placement test", color = FluenSceneGreenSolid, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                }

                Spacer(modifier = Modifier.height(40.dp))

                Button(
                    onClick = {
                        UserPreferences.saveRegion(context, userId, regionText)
                        onNavigateBack()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).background(FluenSceneGradient, RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Text("Save Settings", color = Color.Black, fontFamily = Jakarta, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(32.dp))

                if (!isGuest) Button(
                    onClick = {
                        auth.signOut()
                        googleSignInClient.signOut().addOnCompleteListener {
                            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                            // FIX: Safely unpack the nullable intent
                            intent?.let { safeIntent ->
                                safeIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(safeIntent)
                                (context as? Activity)?.finish()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray, contentColor = Color.White)
                ) {
                    Text("Sign Out / Switch Google Account", fontFamily = Jakarta)
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text(if (isGuest) "Delete My Data From This Phone" else "Delete Account & Personal Data", fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                }

                Spacer(modifier = Modifier.height(32.dp))

                TextButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")))
                        } catch (e: ActivityNotFoundException) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Rate or review FluenScene", color = Color.White, fontFamily = Jakarta)
                }
                Spacer(modifier = Modifier.height(8.dp))

                val privacyUrl = "https://sanjaygireesh.github.io/fluenscene-privacy/"
                Text(
                    text = "Privacy Policy",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl))
                            context.startActivity(intent)
                        },
                    textAlign = TextAlign.Center,
                    fontFamily = Jakarta
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showUnsavedWarning) {
        AlertDialog(
            onDismissRequest = { showUnsavedWarning = false },
            title = { Text("Unsaved Changes", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontFamily = Comfortaa) },
            text = { Text("You changed your region but haven't saved. Go back anyway?", color = Color.White, fontFamily = Jakarta) },
            containerColor = Color(0xFF1E2924),
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedWarning = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red, contentColor = Color.White)
                ) { Text("Discard", fontFamily = Jakarta) }
            },
            dismissButton = {
                Button(
                    onClick = {
                        UserPreferences.saveRegion(context, userId, regionText)
                        showUnsavedWarning = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier.background(FluenSceneGradient, RoundedCornerShape(8.dp)),
                    contentPadding = PaddingValues()
                ) { Box(modifier = Modifier.padding(16.dp, 8.dp)) { Text("Save & Leave", color = Color.Black, fontFamily = Jakarta) } }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteDialog = false },
            title = { Text(if (isGuest) "Delete your data?" else "Delete Account permanently?", color = Color.Red, fontWeight = FontWeight.Bold, fontFamily = Comfortaa) },
            text = {
                Column {
                    Text(if (isGuest) "This cannot be undone. Your progress, phrasebook and saved key will be removed from this phone." else "This cannot be undone. Your account, progress, phrasebook and saved key will be permanently deleted.", color = Color.White, fontFamily = Jakarta)
                    if (deleteError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = deleteError!!, color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }
            },
            containerColor = Color(0xFF1E2924),
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red, contentColor = Color.White),
                    enabled = !isDeleting,
                    onClick = {
                        isDeleting = true
                        val currentUser = auth.currentUser

                        if (isGuest) {
                            UserPreferences.clearLocalData(context, userId)
                            GuestSession.end(context)
                            showDeleteDialog = false
                            onSignInRequested()
                            return@Button
                        }

                        if (userId.isNotEmpty() && currentUser != null) {
                            coroutineScope.launch(Dispatchers.IO) { // Best practice: Run DB tasks in background
                                try {
                                    // 1. Erase Firestore Data First (This works perfectly)
                                    db.collection("users").document(userId).delete().await()

                                    // 2. Clear Local Preferences
                                    UserPreferences.clearLocalData(context, userId)

                                    // 3. Try to delete the Auth Account safely
                                    try {
                                        currentUser.delete().await()
                                    } catch (e: Exception) {
                                        // If Firebase complains about "Recent Login Required",
                                        // we just swallow the error because their data is already safely wiped.
                                    }

                                    // 4. Force Sign Out of Firebase and Google
                                    auth.signOut()
                                    try { googleSignInClient.signOut().await() } catch (e: Exception) {}

                                    // 5. Update UI and Restart App Smoothly
                                    withContext(Dispatchers.Main) {
                                        isDeleting = false
                                        showDeleteDialog = false

                                        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                                        // FIX: Safely unpack the nullable intent
                                        intent?.let { safeIntent ->
                                            safeIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                            context.startActivity(safeIntent)
                                            (context as? Activity)?.finish()
                                        }
                                    }

                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        isDeleting = false
                                        deleteError = "Network Error: Please check your internet and try again."
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text(if (isDeleting) "Deleting..." else "Confirm Delete", fontFamily = Jakarta)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }, enabled = !isDeleting) {
                    Text("Cancel", color = Color.Gray, fontFamily = Jakarta)
                }
            }
        )
    }
}

@Composable
fun LocalVideoLibrary(
    selectedFolder: String?,
    onFolderSelected: (String?) -> Unit,
    onVideoSelected: (List<Uri>, Int) -> Unit,
    onSettingsClicked: () -> Unit
) {
    val context = LocalContext.current
    var videoList by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }
    var showStorageDisclosure by remember { mutableStateOf(false) }
    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean -> hasPermission = granted }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            videoList = loadVideosFromStorage(context)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundParticles")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(animation = tween(200000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "MasterTime"
    )

    val particles = remember {
        List(6) {
            GlassParticle(
                type = GlassShapeType.entries.random(),
                size = Random.nextFloat() * 150f + 80f,
                centerX = Random.nextFloat(), centerY = Random.nextFloat(),
                orbitPhaseX = Random.nextFloat() * (2 * Math.PI).toFloat(), orbitPhaseY = Random.nextFloat() * (2 * Math.PI).toFloat(),
                speedX = (Random.nextFloat() * 0.005f) + 0.002f, speedY = (Random.nextFloat() * 0.005f) + 0.002f,
                orbitRadiusX = Random.nextFloat() * 0.3f + 0.1f, orbitRadiusY = Random.nextFloat() * 0.3f + 0.1f,
                rotationSpeed = (Random.nextFloat() * 0.05f) - 0.02f
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientGreenGlow()

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val subtleGreen = Color(0xFF2ADF8E)

            fun draw3DGlassSphere(x: Float, y: Float, radius: Float) {
                val sphereBrush = Brush.radialGradient(colors = listOf(subtleGreen.copy(alpha = 0.08f), subtleGreen.copy(alpha = 0.01f), Color.Transparent), center = Offset(x - radius * 0.3f, y - radius * 0.3f), radius = radius * 1.5f)
                val edgeBrush = Brush.linearGradient(colors = listOf(subtleGreen.copy(alpha = 0.15f), Color.Transparent), start = Offset(x - radius, y - radius), end = Offset(x + radius, y + radius))
                drawCircle(brush = sphereBrush, radius = radius, center = Offset(x, y))
                drawCircle(brush = edgeBrush, radius = radius, center = Offset(x, y), style = Stroke(width = 1f))
            }

            fun draw3DGlassCube(x: Float, y: Float, cubeSize: Float, rotation: Float) {
                rotate(degrees = rotation, pivot = Offset(x + cubeSize / 2, y + cubeSize / 2)) {
                    val cubeBrush = Brush.linearGradient(colors = listOf(subtleGreen.copy(alpha = 0.05f), Color.Transparent), start = Offset(x, y), end = Offset(x + cubeSize, y + cubeSize))
                    val edgeBrush = Brush.linearGradient(colors = listOf(subtleGreen.copy(alpha = 0.15f), Color.Transparent, subtleGreen.copy(alpha = 0.05f)), start = Offset(x, y), end = Offset(x + cubeSize, y + cubeSize))
                    val cornerRad = CornerRadius(cubeSize * 0.3f, cubeSize * 0.3f)
                    drawRoundRect(brush = cubeBrush, topLeft = Offset(x, y), size = Size(cubeSize, cubeSize), cornerRadius = cornerRad)
                    drawRoundRect(brush = edgeBrush, topLeft = Offset(x, y), size = Size(cubeSize, cubeSize), cornerRadius = cornerRad, style = Stroke(width = 1f))
                }
            }

            fun draw3DGlassCapsule(x: Float, y: Float, baseSize: Float, rotation: Float) {
                val capWidth = baseSize; val capHeight = baseSize * 2.5f
                rotate(degrees = rotation, pivot = Offset(x + capWidth / 2, y + capHeight / 2)) {
                    val capBrush = Brush.linearGradient(colors = listOf(subtleGreen.copy(alpha = 0.06f), Color.Transparent), start = Offset(x, y), end = Offset(x + capWidth, y + capHeight))
                    val edgeBrush = Brush.linearGradient(colors = listOf(subtleGreen.copy(alpha = 0.15f), Color.Transparent, subtleGreen.copy(alpha = 0.05f)), start = Offset(x, y), end = Offset(x + capWidth, y + capHeight))
                    val cornerRad = CornerRadius(capWidth / 2, capWidth / 2)
                    drawRoundRect(brush = capBrush, topLeft = Offset(x, y), size = Size(capWidth, capHeight), cornerRadius = cornerRad)
                    drawRoundRect(brush = edgeBrush, topLeft = Offset(x, y), size = Size(capWidth, capHeight), cornerRadius = cornerRad, style = Stroke(width = 1f))
                }
            }

            particles.forEach { p ->
                val currentX = (w * p.centerX) + (cos(time * p.speedX + p.orbitPhaseX) * w * p.orbitRadiusX).toFloat()
                val currentY = (h * p.centerY) + (sin(time * p.speedY + p.orbitPhaseY) * h * p.orbitRadiusY).toFloat()
                val currentRot = time * p.rotationSpeed * 50f
                when (p.type) {
                    GlassShapeType.SPHERE -> draw3DGlassSphere(currentX, currentY, p.size / 2)
                    GlassShapeType.CUBE -> draw3DGlassCube(currentX, currentY, p.size, currentRot)
                    GlassShapeType.CAPSULE -> draw3DGlassCapsule(currentX, currentY, p.size / 1.5f, currentRot)
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).systemBarsPadding()) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSettingsClicked) {
                        Icon(imageVector = Icons.Default.Menu, contentDescription = "Settings", tint = FluenSceneGreenSolid, modifier = Modifier.size(32.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("FluenScene", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = Comfortaa)
                        Text("Select a video to learn", style = TextStyle(brush = FluenSceneGradient), fontSize = 12.sp, fontFamily = Jakarta)
                    }
                }
            }

            if (!hasPermission) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Button(onClick = {
                        showStorageDisclosure = true
                    }) { Text("Grant Storage Permission") }
                }

                if (showStorageDisclosure) {
                    AlertDialog(
                        onDismissRequest = { showStorageDisclosure = false },
                        title = { Text("Storage Access Required", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontFamily = Comfortaa) },
                        text = {
                            Text("FluenScene requires access to your device's video files and external storage so you can select and play your locally downloaded movies to learn from them. We only access the media files you explicitly choose to play.", color = Color.White, fontFamily = Jakarta)
                        },
                        containerColor = Color(0xFF1E2924),
                        confirmButton = {
                            Button(
                                onClick = {
                                    showStorageDisclosure = false
                                    val targetPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
                                    permissionLauncher.launch(targetPermission)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                modifier = Modifier.background(FluenSceneGradient, RoundedCornerShape(8.dp))
                            ) { Text("I Agree", color = Color.Black, fontFamily = Jakarta, fontWeight = FontWeight.Bold) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showStorageDisclosure = false }) {
                                Text("Deny", color = Color.Gray, fontFamily = Jakarta)
                            }
                        }
                    )
                }

            } else if (videoList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No playable videos found.", color = Color.Gray, fontFamily = Jakarta)
                }
            } else {
                val groupedVideos = videoList.groupBy { video: LocalVideo -> video.folder }

                if (selectedFolder == null) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 90.dp)
                    ) {
                        items(groupedVideos.keys.toList().sorted()) { folder: String ->
                            Card(
                                modifier = Modifier.fillMaxWidth().border(1.dp, Color(0x332ADF8E), RoundedCornerShape(12.dp)).clickable { onFolderSelected(folder) },
                                colors = CardDefaults.cardColors(containerColor = Color(0x660A1F14))
                            ) {
                                Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.Folder, contentDescription = "Folder", tint = FluenSceneGreenSolid, modifier = Modifier.size(48.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(folder, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = Jakarta, maxLines = 1, textAlign = TextAlign.Center)
                                    Text("${groupedVideos[folder]?.size ?: 0} Videos", color = Color.Gray, fontSize = 12.sp, fontFamily = Jakarta)
                                }
                            }
                        }
                    }
                } else {
                    val folderVideos = groupedVideos[selectedFolder] ?: emptyList()
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 90.dp)) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onFolderSelected(null) }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                                }
                                Text(selectedFolder, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = Comfortaa)
                            }
                        }
                        items(folderVideos) { video: LocalVideo ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).border(1.dp, Color(0x332ADF8E), RoundedCornerShape(12.dp)).clickable {
                                    onVideoSelected(folderVideos.map { it.uri }, folderVideos.indexOf(video))
                                },
                                colors = CardDefaults.cardColors(containerColor = Color(0x660A1F14))
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    VideoThumbnail(uri = video.uri, videoId = video.id, modifier = Modifier.size(80.dp, 60.dp).clip(RoundedCornerShape(8.dp)))
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(video.name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, fontFamily = Jakarta)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(video.duration, color = Color.Gray, fontSize = 12.sp, fontFamily = Jakarta)
                                            Text(video.size, style = TextStyle(brush = FluenSceneGradient), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun playbackErrorMessage(code: Int): String = when (code) {
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND, PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
        "This video can't be opened any more. It may have been moved or deleted."
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED, PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ->
        "This phone can't play this video's format. An MP4 (H.264) copy will work."
    else -> "This video stopped playing (${PlaybackException.getErrorCodeName(code)})."
}

@Composable
fun VideoPlayerScreen(playlist: List<Uri>, startIndex: Int, onDismissPlayer: () -> Unit, userId: String) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT

    val userRegion = remember(userId) { UserPreferences.getUserRegion(context, userId) }
    val coroutineScope = rememberCoroutineScope()
    val activity = context as? ComponentActivity

    val vibrator = remember { context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator }
    val performHardVibration = {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(25, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(25)
            }
        } catch (e: Exception) {}
    }

    var currentSubtitleText by remember { mutableStateOf("") }
    var aiExplanationText by remember { mutableStateOf<String?>(null) }
    var isThinking by remember { mutableStateOf(false) }
    var insightIsError by remember { mutableStateOf(false) }
    var explainedLine by remember { mutableStateOf("") }
    var isPhraseSaved by remember { mutableStateOf(false) }
    var lastCueStartMs by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var volumeAccumulator by remember { mutableFloatStateOf(0f) }
    var subtitleSize by remember { mutableIntStateOf(UserPreferences.getSubtitleSize(context)) }
    val speak = rememberSpeaker()
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var gestureIndicatorText by remember { mutableStateOf<String?>(null) }
    var seekPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val mediaRetriever = remember { MediaMetadataRetriever() }
    var lastFrameExtractionTime by remember { mutableLongStateOf(0L) }
    var isScrubbingBar by remember { mutableStateOf(false) }
    var scrubBarTimeString by remember { mutableStateOf("") }
    var isSubtitleEnabled by remember { mutableStateOf(true) }

    var showRemainingTime by remember { mutableStateOf(false) }

    var showLangMenu by remember { mutableStateOf(false) }
    var textTracks by remember { mutableStateOf<List<Triple<String, Int, Int>>>(emptyList()) }
    var hasEmbeddedSubtitles by remember { mutableStateOf(true) }
    var autoSubtitlesChecked by remember { mutableStateOf(false) }
    var isGeneratingSubtitles by remember { mutableStateOf(false) }
    var subtitleGenProgressText by remember { mutableStateOf("") }
    var showSubtitleGenDisclosure by remember { mutableStateOf(false) }

    var showSettingsMenu by remember { mutableStateOf(false) }
    var showAudioTracksMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var audioTracks by remember { mutableStateOf<List<Triple<String, Int, Int>>>(emptyList()) }

    var hasSeenSubTutorial by remember(userId) { mutableStateOf(UserPreferences.hasSeenSubTutorial(context, userId)) }

    var areControlsVisible by remember { mutableStateOf(true) }
    var underlyingPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var isInPipMode by remember { mutableStateOf(false) }

    var volumeMultiplier by remember { mutableIntStateOf(1) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }

    val dynamicSpeedLevels = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f)
    var currentDynamicSpeedIndex by remember { mutableIntStateOf(3) }
    var isDynamicSpeedActive by remember { mutableStateOf(false) }
    var speedSwipeAccumulator by remember { mutableFloatStateOf(0f) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Crop",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch"
    )
    var currentResizeModeIndex by remember { mutableIntStateOf(0) }

    var customSubtitleUri by remember { mutableStateOf<Uri?>(null) }
    // True while the generated subtitles stop before the end of the video.
    var areSubtitlesPartial by remember { mutableStateOf(false) }
    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) { customSubtitleUri = uri; areSubtitlesPartial = false }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }

    var isPlaying by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var videoDuration by remember { mutableLongStateOf(0L) }

    var sessionLearningSeconds by remember { mutableLongStateOf(0L) }

    val exoPlayer = remember {
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            .setEnableDecoderFallback(true)

        ExoPlayer.Builder(context, renderersFactory).build().apply {
            // Pause for calls and other apps, and when headphones are unplugged.
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                true
            )
            setHandleAudioBecomingNoisy(true)

            val mediaItems = playlist.map { MediaItem.fromUri(it) }
            setMediaItems(mediaItems, startIndex, C.TIME_UNSET)

            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !isSubtitleEnabled)
                .setPreferredTextLanguage("en")
                .setSelectUndeterminedTextLanguage(true)
                .build()

            addListener(object : Player.Listener {
                override fun onCues(cueGroup: CueGroup) {
                    val line = cueGroup.cues.joinToString("\n") { it.text?.toString() ?: "" }
                    if (line.isNotBlank() && line != currentSubtitleText) lastCueStartMs = this@apply.currentPosition.coerceAtLeast(0L)
                    currentSubtitleText = line
                }
                override fun onPlayerError(error: PlaybackException) {
                    playerError = playbackErrorMessage(error.errorCode)
                }
                override fun onIsPlayingChanged(isPlayingChange: Boolean) {
                    isPlaying = isPlayingChange
                    // Leaving the app only shrinks the video to a window while it is playing.
                    isVideoPlayingGlobally = isPlayingChange
                }
                override fun onTracksChanged(tracks: Tracks) {
                    if (!autoSubtitlesChecked) {
                        autoSubtitlesChecked = true
                        hasEmbeddedSubtitles = tracks.groups.any { it.type == C.TRACK_TYPE_TEXT }

                        if (!hasEmbeddedSubtitles) {
                            val targetUri = currentMediaItem?.localConfiguration?.uri
                            if (targetUri != null) {
                                val cached = AutoSubtitleGenerator.getCachedSubtitleFile(context, targetUri)
                                if (cached.exists() && cached.length() > 0) {
                                    customSubtitleUri = Uri.fromFile(cached)
                                } else AutoSubtitleGenerator.getPartialSubtitleFile(context, targetUri)?.let {
                                    customSubtitleUri = Uri.fromFile(it)
                                    areSubtitlesPartial = true
                                }
                            }
                        }
                    }

                    // --- ADD THIS TO FORCE-ENABLE THE TRACK ---
                    if (customSubtitleUri != null && isSubtitleEnabled) {
                        var isTextTrackSelected = false
                        var firstTextGroup: androidx.media3.common.Tracks.Group? = null

                        for (group in tracks.groups) {
                            if (group.type == C.TRACK_TYPE_TEXT) {
                                if (firstTextGroup == null) firstTextGroup = group
                                if (group.isSelected) isTextTrackSelected = true
                            }
                        }

                        // If ExoPlayer ignored the generated track, force select it!
// If ExoPlayer ignored the generated track, force select it!
                        if (!isTextTrackSelected && firstTextGroup != null) {
                            val override = androidx.media3.common.TrackSelectionOverride(
                                firstTextGroup.mediaTrackGroup, 0
                            )
                            this@apply.trackSelectionParameters = this@apply.trackSelectionParameters.buildUpon()
                                .setOverrideForType(override)
                                .build()
                        }
                    }
                }
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        videoDuration = duration.coerceAtLeast(0L)
                    }
                }
                override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                    currentPosition = currentPosition.coerceAtLeast(0L)
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    super.onMediaItemTransition(mediaItem, reason)
                    currentSubtitleText = ""
                    aiExplanationText = null


                    val localUri = mediaItem?.localConfiguration?.uri
                    if (localUri != null) {
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                mediaRetriever.setDataSource(context, localUri)
                            } catch (e: Exception) { }
                        }
                    }
                }
            })
        }
    }

    LaunchedEffect(isPlaying, isScrubbingBar) {
        while(isPlaying) {
            if(!isScrubbingBar) {
                currentPosition = exoPlayer.currentPosition
            }
            delay(1000)
            sessionLearningSeconds++
            // Saved as we go, so progress survives if Android closes the app.
            if (sessionLearningSeconds >= 30) {
                LearnerStore.addWatchTime(context, userId, sessionLearningSeconds)
                sessionLearningSeconds = 0
                exoPlayer.currentMediaItem?.localConfiguration?.uri?.let {
                    UserPreferences.saveVideoPosition(context, it.toString(), exoPlayer.currentPosition)
                }
            }
        }
    }

    // Subtitles are tappable once the controls are out of the way.
    LaunchedEffect(areControlsVisible, isPlaying, isScrubbingBar, showLangMenu, showSettingsMenu, showAudioTracksMenu, showSpeedMenu, showSubtitleGenDisclosure) {
        val menuOpen = showLangMenu || showSettingsMenu || showAudioTracksMenu || showSpeedMenu || showSubtitleGenDisclosure
        if (areControlsVisible && isPlaying && !isScrubbingBar && !menuOpen) {
            delay(4000)
            areControlsVisible = false
        }
    }

    // Covers the screen being locked and the small window being closed.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) exoPlayer.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(customSubtitleUri) {
        if (customSubtitleUri != null) {
            val currentMediaItem = exoPlayer.currentMediaItem
            if (currentMediaItem != null) {
                val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(customSubtitleUri!!)
                    .setMimeType(withContext(Dispatchers.IO) { detectSubtitleMime(context, customSubtitleUri!!) })
                    .setLanguage("en")
                    .setLabel(if (customSubtitleUri?.scheme == "file") "English (AI Generated)" else "Loaded file")
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_FORCED)
                    .build()

                val updatedMediaItem = currentMediaItem.buildUpon()
                    .setMediaId("subbed_" + System.currentTimeMillis()) // Absolute Cache Bust
                    .setSubtitleConfigurations(listOf(subtitleConfig))
                    .build()

                val pos = exoPlayer.currentPosition
                val playWhenReady = exoPlayer.playWhenReady

                // NUCLEAR RELOAD: Set it as if it's a brand new video to force the pipeline to rebuild
                exoPlayer.setMediaItem(updatedMediaItem, pos)

                // Aggressively force text track to ON
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setPreferredTextLanguage("en")
                    .build()

                exoPlayer.prepare()
                exoPlayer.playWhenReady = playWhenReady
            }
        }
    }

    DisposableEffect(Unit) {
        val window = activity?.window
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowInsetsControllerCompat(window, window.decorView).let { controller ->
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }

        val pipListener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPipMode = info.isInPictureInPictureMode
            if (isInPipMode) {
                areControlsVisible = false
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activity?.addOnPictureInPictureModeChangedListener(pipListener)
        }

        val savedPos = UserPreferences.getVideoPosition(context, playlist[startIndex].toString())
        exoPlayer.seekTo(startIndex, savedPos)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        onDispose {
            isVideoPlayingGlobally = false
            loudnessEnhancer?.release()
            try { mediaRetriever.release() } catch (e: Exception) {}
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activity?.removeOnPictureInPictureModeChangedListener(pipListener)
            }
            if (window != null) {
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

            val currentUri = exoPlayer.currentMediaItem?.localConfiguration?.uri
            if (currentUri != null) {
                val length = exoPlayer.duration.coerceAtLeast(0L)
                // A finished film starts from the beginning next time.
                val resumeAt = exoPlayer.currentPosition.takeIf { length == 0L || it < length * 95 / 100 } ?: 0L
                UserPreferences.saveVideoPosition(context, currentUri.toString(), resumeAt)
                RecentStore.record(context, userId, currentUri, resumeAt, length)
            }

            LearnerStore.addWatchTime(context, userId, sessionLearningSeconds)

            exoPlayer.release()
        }
    }

    var isHorizontalSeeking by remember { mutableStateOf(false) }
    var seekAccumulator by remember { mutableFloatStateOf(0f) }
    var seekStartPosition by remember { mutableStateOf(0L) }
    var wasPlayingBeforeScrub by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    subtitleView?.visibility = View.INVISIBLE
                    underlyingPlayerView = this
                }
            },
            update = { view -> view.resizeMode = resizeModes[currentResizeModeIndex].first },
            modifier = Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { if (!isInPipMode) areControlsVisible = !areControlsVisible },
                        onDoubleTap = {
                            if (!isInPipMode) {
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                performHardVibration()
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            if (!isInPipMode && exoPlayer.isPlaying) {
                                isDynamicSpeedActive = true
                                currentDynamicSpeedIndex = dynamicSpeedLevels.indexOf(playbackSpeed).coerceAtLeast(3)
                                speedSwipeAccumulator = 0f
                                exoPlayer.playbackParameters = PlaybackParameters(dynamicSpeedLevels[currentDynamicSpeedIndex])
                                performHardVibration()
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (isDynamicSpeedActive) {
                                change.consume()
                                speedSwipeAccumulator += dragAmount.x
                                val threshold = 80f
                                if (abs(speedSwipeAccumulator) >= threshold) {
                                    val steps = (speedSwipeAccumulator / threshold).toInt()
                                    val newIndex = (currentDynamicSpeedIndex + steps).coerceIn(0, dynamicSpeedLevels.size - 1)
                                    if (newIndex != currentDynamicSpeedIndex) {
                                        currentDynamicSpeedIndex = newIndex
                                        speedSwipeAccumulator = 0f
                                        exoPlayer.playbackParameters = PlaybackParameters(dynamicSpeedLevels[currentDynamicSpeedIndex])
                                        performHardVibration()
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            if (isDynamicSpeedActive) {
                                isDynamicSpeedActive = false
                                exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
                            }
                        },
                        onDragCancel = {
                            if (isDynamicSpeedActive) {
                                isDynamicSpeedActive = false
                                exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isHorizontalSeeking = false
                            volumeAccumulator = 0f
                            seekAccumulator = 0f
                            seekStartPosition = exoPlayer.currentPosition
                        },
                        onDragEnd = {
                            if (!isInPipMode) {
                                gestureIndicatorText = null
                                isHorizontalSeeking = false
                                seekPreviewBitmap = null
                            }
                        },
                        onDragCancel = {
                            if (!isInPipMode) {
                                gestureIndicatorText = null
                                isHorizontalSeeking = false
                                seekPreviewBitmap = null
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (isInPipMode || isDynamicSpeedActive) return@detectDragGestures
                            change.consume()
                            val halfWidth = size.width / 2

                            if (!isHorizontalSeeking && abs(dragAmount.x) > abs(dragAmount.y) && abs(dragAmount.x) > 2f) {
                                isHorizontalSeeking = true
                            }

                            if (isHorizontalSeeking) {
                                seekAccumulator += dragAmount.x
                                val seekOffset = (seekAccumulator * 80).toLong()
                                val targetPos = (seekStartPosition + seekOffset).coerceIn(0, exoPlayer.duration.coerceAtLeast(0))
                                exoPlayer.seekTo(targetPos)
                                currentPosition = targetPos

                                if (System.currentTimeMillis() - lastFrameExtractionTime > 300) {
                                    lastFrameExtractionTime = System.currentTimeMillis()
                                    extractSeekPreviewFrame(targetPos, mediaRetriever, coroutineScope) { bmp -> seekPreviewBitmap = bmp }
                                }

                                gestureIndicatorText = "Seek: ${formatTime(targetPos)}"
                            } else {
                                val sensitivity = 0.005f
                                if (change.position.x < halfWidth) {
                                    activity?.window?.let { window ->
                                        val lp = window.attributes
                                        var currentBrightness = lp.screenBrightness
                                        if (currentBrightness < 0) currentBrightness = 0.5f
                                        currentBrightness = (currentBrightness - (dragAmount.y * sensitivity)).coerceIn(0.01f, 1.0f)
                                        lp.screenBrightness = currentBrightness
                                        window.attributes = lp
                                        gestureIndicatorText = "Brightness: ${(currentBrightness * 100).toInt()}%"
                                    }
                                } else {
                                    val maxVol = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                                    val currentVol = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                                    // Volume moves in whole steps, so small movements are added up first.
                                    volumeAccumulator -= dragAmount.y * sensitivity * maxVol
                                    val delta = volumeAccumulator.toInt()
                                    volumeAccumulator -= delta
                                    val targetVol = (currentVol + delta).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, targetVol, 0)
                                    gestureIndicatorText = "Volume: $targetVol / $maxVol"
                                }
                            }
                        }
                    )
                }
        )

        AnimatedVisibility(
            visible = areControlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).displayCutoutPadding().padding(top = 24.dp, start = 16.dp, end = 16.dp)
        ) {
            val containerModifier = if (isPortrait) {
                Modifier
                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                    .border(1.dp, FluenSceneGreenSolid.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            } else {
                Modifier
                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                    .border(1.dp, FluenSceneGreenSolid.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            }

            Box(modifier = containerModifier) {
                if (isPortrait) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismissPlayer, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Player", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                            Text(
                                text = "Vol ${volumeMultiplier}00%",
                                color = if (volumeMultiplier > 1) Color.Red else FluenSceneGreenSolid,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.clickable {
                                    volumeMultiplier = if (volumeMultiplier == 3) 1 else volumeMultiplier + 1
                                    try {
                                        if (loudnessEnhancer == null && exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                                            loudnessEnhancer = LoudnessEnhancer(exoPlayer.audioSessionId)
                                        }
                                        val gainMb = when (volumeMultiplier) {
                                            2 -> 1500
                                            3 -> 3000
                                            else -> 0
                                        }
                                        loudnessEnhancer?.setTargetGain(gainMb)
                                        loudnessEnhancer?.enabled = (volumeMultiplier > 1)
                                        performHardVibration()
                                    } catch (e: Exception) { e.printStackTrace() }
                                }
                            )
                            Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                            Text(
                                text = resizeModes[currentResizeModeIndex].second,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.clickable {
                                    currentResizeModeIndex = (currentResizeModeIndex + 1) % resizeModes.size
                                    performHardVibration()
                                }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.width(200.dp).height(1.dp), color = Color.DarkGray)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSubtitleEnabled) "CC: ON" else "CC: OFF",
                                color = if (isSubtitleEnabled) FluenSceneGreenSolid else Color.Gray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.clickable {
                                    isSubtitleEnabled = !isSubtitleEnabled
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !isSubtitleEnabled)
                                        .build()
                                    performHardVibration()
                                }
                            )
                            Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                            Text(
                                text = "Load CC",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.clickable {
                                    exoPlayer.pause()
                                subtitlePickerLauncher.launch("*/*")
                                    performHardVibration()
                                }
                            )
                            Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                            IconButton(
                                onClick = {
                                    val currentOrientation = activity?.resources?.configuration?.orientation
                                    if (currentOrientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                    } else {
                                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    }
                                    performHardVibration()
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.ScreenRotation, contentDescription = "Rotate Screen", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismissPlayer, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Player", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                        Text(
                            text = "Vol ${volumeMultiplier}00%",
                            color = if (volumeMultiplier > 1) Color.Red else FluenSceneGreenSolid,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.clickable {
                                volumeMultiplier = if (volumeMultiplier == 3) 1 else volumeMultiplier + 1
                                try {
                                    if (loudnessEnhancer == null && exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                                        loudnessEnhancer = LoudnessEnhancer(exoPlayer.audioSessionId)
                                    }
                                    val gainMb = when (volumeMultiplier) {
                                        2 -> 1500
                                        3 -> 3000
                                        else -> 0
                                    }
                                    loudnessEnhancer?.setTargetGain(gainMb)
                                    loudnessEnhancer?.enabled = (volumeMultiplier > 1)
                                    performHardVibration()
                                } catch (e: Exception) { e.printStackTrace() }
                            }
                        )
                        Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                        Text(
                            text = resizeModes[currentResizeModeIndex].second,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.clickable {
                                currentResizeModeIndex = (currentResizeModeIndex + 1) % resizeModes.size
                                performHardVibration()
                            }
                        )
                        Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                        Text(
                            text = if (isSubtitleEnabled) "CC: ON" else "CC: OFF",
                            color = if (isSubtitleEnabled) FluenSceneGreenSolid else Color.Gray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.clickable {
                                isSubtitleEnabled = !isSubtitleEnabled
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !isSubtitleEnabled)
                                    .build()
                                performHardVibration()
                            }
                        )
                        Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                        Text(
                            text = "Load CC",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.clickable {
                                exoPlayer.pause()
                                subtitlePickerLauncher.launch("*/*")
                                performHardVibration()
                            }
                        )
                        Box(modifier = Modifier.height(16.dp).width(1.dp).background(Color.DarkGray))
                        IconButton(
                            onClick = {
                                val currentOrientation = activity?.resources?.configuration?.orientation
                                if (currentOrientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                } else {
                                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                                performHardVibration()
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Filled.ScreenRotation, contentDescription = "Rotate Screen", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = areControlsVisible && !isInPipMode && (customSubtitleUri == null || areSubtitlesPartial) &&
                    (!hasEmbeddedSubtitles || isGeneratingSubtitles || areSubtitlesPartial),
            enter = fadeIn(),
            exit = fadeOut(),
            // Pushed down further in portrait mode to clear the rotate/volume controls completely
            modifier = Modifier.align(Alignment.TopEnd).displayCutoutPadding().padding(
                top = if (isPortrait) 200.dp else 100.dp,
                end = 16.dp
            )
        ) {
            Box(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                    .border(1.dp, FluenSceneGreenSolid.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .clickable(enabled = !isGeneratingSubtitles) { showSubtitleGenDisclosure = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isGeneratingSubtitles) {
                        CircularProgressIndicator(color = FluenSceneGreenSolid, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(subtitleGenProgressText.ifBlank { "Generating..." }, color = Color.White, fontSize = 12.sp, fontFamily = Jakarta)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (areSubtitlesPartial) "Continue AI Subtitles" else "Generate AI Subtitles", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                    }
                }
            }
        }

        if (showSubtitleGenDisclosure) {
            val aiMode = AiEngine.mode(context, userId)
            AlertDialog(
                onDismissRequest = { showSubtitleGenDisclosure = false },
                title = { Text("Generate Subtitles with AI", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontFamily = Comfortaa) },
                text = {
                    val service = if (aiMode == AiMode.GROQ) "Groq, using your own key," else "Google Gemini"
                    val allowance = if (aiMode == AiMode.GROQ) "" else
                        "\n\nFree minutes left today: ${AiAllowance.subtitleSecondsLeft(context) / 60}. A longer video can be continued tomorrow." +
                            "\n\nGoogle may use the audio to improve its products, and people may review it."
                    Text(
                        "FluenScene sends this video's audio to $service in short parts and turns the speech into subtitles. A full movie takes several minutes. Keep the video open; finished parts are saved.$allowance",
                        color = Color.White, fontFamily = Jakarta
                    )
                },
                containerColor = Color(0xFF1E2924),
                confirmButton = {
                    Button(
                        onClick = {
                            showSubtitleGenDisclosure = false
                            // The button itself says "I'm 18 or older" when free AI is still off.
                            if (aiMode == AiMode.OFF) UserPreferences.setFreeAiOn(context, userId, true)
                            isGeneratingSubtitles = true
                            coroutineScope.launch {
                                val targetUri = exoPlayer.currentMediaItem?.localConfiguration?.uri ?: playlist[startIndex]
                                var message: String? = null
                                try {
                                    val result = AutoSubtitleGenerator.generate(context, targetUri, userId, videoDuration) { chunkIndex, totalChunks ->
                                        subtitleGenProgressText = "Transcribing $chunkIndex / $totalChunks"
                                    }
                                    message = result.note
                                    if (result.file == null) {
                                        message = "No speech could be read from this video's audio."
                                    } else if (exoPlayer.currentMediaItem?.localConfiguration?.uri == targetUri) {
                                        customSubtitleUri = Uri.fromFile(result.file)
                                        areSubtitlesPartial = !result.isComplete
                                    }
                                } catch (e: AiException) {
                                    message = e.message
                                } finally {
                                    isGeneratingSubtitles = false
                                }
                                message?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier.background(FluenSceneGradient, RoundedCornerShape(8.dp))
                    ) { Text(if (aiMode == AiMode.OFF) "I'm 18 or older, generate" else if (areSubtitlesPartial) "Continue" else "Generate", color = Color.Black, fontFamily = Jakarta, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showSubtitleGenDisclosure = false }) {
                        Text("Not now", color = Color.Gray, fontFamily = Jakarta)
                    }
                }
            )
        }
        AnimatedVisibility(
            visible = areControlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val skipSize = if (isPortrait) 48.dp else 40.dp
            val playBtnOuterSize = if (isPortrait) 72.dp else 64.dp
            val playBtnInnerSize = if (isPortrait) 56.dp else 48.dp
            val skipIconSize = if (isPortrait) 24.dp else 22.dp
            val playIconSize = if (isPortrait) 32.dp else 28.dp

            Row(
                modifier = Modifier.fillMaxWidth(if (isPortrait) 1f else 0.5f),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Rewind 5 Seconds
                Box(modifier = Modifier.size(skipSize).clickable { exoPlayer.seekTo((currentPosition - 5000).coerceAtLeast(0)) }, contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.background(Color.Black.copy(alpha=0.6f), CircleShape).padding(8.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Filled.FastRewind, contentDescription = null, tint = Color.White, modifier = Modifier.size(skipIconSize))
                            if (!isPortrait) {
                                Text("5", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.offset(y = (-4).dp))
                            }
                        }
                    }
                }

                // 2. Play / Pause Button
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(playBtnOuterSize)) {
                    Box(modifier = Modifier
                        .size(playBtnInnerSize + 16.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(FluenSceneGreenSolid.copy(alpha = 0.6f), Color.Transparent)
                            ),
                            shape = CircleShape
                        )
                    )
                    Box(modifier = Modifier
                        .size(playBtnInnerSize)
                        .background(FluenSceneGreenSolid, CircleShape)
                        .clickable { if (isPlaying) exoPlayer.pause() else exoPlayer.play() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(playIconSize)
                        )
                    }
                }

// 3. Fast Forward 15 Seconds
                Box(modifier = Modifier.size(skipSize).clickable { exoPlayer.seekTo((currentPosition + 15000).coerceAtMost(videoDuration)) }, contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.background(Color.Black.copy(alpha=0.6f), CircleShape).padding(8.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Filled.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(skipIconSize))
                            if (!isPortrait) {
                                Text("15", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.offset(y = (-4).dp))
                            }
                        }
                    }
                } // 1. Closes Fast Forward Box
            } // 2. Closes the Row
        } // 3. Closes the Center Controls AnimatedVisibility

        AnimatedVisibility(
            visible = areControlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (isPortrait) 32.dp else 24.dp, start = 24.dp, end = 24.dp)
        ) {
            val scrubberModifier = if (isPortrait) {
                Modifier
                    .fillMaxWidth(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            } else {
                Modifier
                    .fillMaxWidth(0.95f)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            }

            Column(
                modifier = scrubberModifier,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Slider(
                    value = if (videoDuration > 0) currentPosition.toFloat() / videoDuration.toFloat() else 0f,
                    onValueChange = { percent ->
                        isScrubbingBar = true
                        val newPos = (percent * videoDuration).toLong()
                        currentPosition = newPos
                        exoPlayer.seekTo(newPos)
                        scrubBarTimeString = formatTime(newPos)
                        if (System.currentTimeMillis() - lastFrameExtractionTime > 150) {
                            lastFrameExtractionTime = System.currentTimeMillis()
                            extractSeekPreviewFrame(newPos, mediaRetriever, coroutineScope) { bmp -> seekPreviewBitmap = bmp }
                        }
                    },
                    onValueChangeFinished = {
                        isScrubbingBar = false
                        seekPreviewBitmap = null
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = FluenSceneGreenSolid,
                        activeTrackColor = FluenSceneGreenSolid,
                        inactiveTrackColor = Color.DarkGray
                    ),
                    modifier = Modifier.fillMaxWidth(1f).height(if (isPortrait) 40.dp else 24.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showRemainingTime) "-${formatTime(videoDuration - currentPosition)}" else "${formatTime(currentPosition)}  •  ${formatTime(videoDuration)}",
                        color = FluenSceneGreenSolid,
                        // Shrinks in portrait
                        fontSize = if (isPortrait) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { showRemainingTime = !showRemainingTime }
                    )

                    // Reduces gap in portrait
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isPortrait) 20.dp else 36.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // ----------------------------------------------------
                        // 1. CC: LANG BOX
                        // ----------------------------------------------------
                        Box {
                            Text(
                                text = "CC: LANG",
                                color = FluenSceneGreenSolid,
                                fontWeight = FontWeight.Bold,
                                // Shrinks in portrait
                                fontSize = if (isPortrait) 13.sp else 16.sp,
                                modifier = Modifier.clickable {
                                    val tracks = mutableListOf<Triple<String, Int, Int>>()
                                    val groups = exoPlayer.currentTracks.groups
                                    for (i in groups.indices) {
                                        val group = groups[i]
                                        if (group.type == C.TRACK_TYPE_TEXT) {
                                            for (j in 0 until group.length) {
                                                val format = group.mediaTrackGroup.getFormat(j)
                                                val langName = format.language?.uppercase() ?: format.label ?: "TRACK ${j+1}"
                                                tracks.add(Triple(langName, i, j))
                                            }
                                        }
                                    }
                                    textTracks = tracks
                                    showLangMenu = true
                                }
                            )

                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false }
                            ) {
                                if (textTracks.isEmpty()) {
                                    DropdownMenuItem(text = { Text("No Subtitles Found", color = Color.Gray) }, onClick = { showLangMenu = false })
                                } else {
                                    textTracks.forEach { track ->
                                        DropdownMenuItem(
                                            text = { Text(track.first, color = Color.White) },
                                            onClick = {
                                                val override = androidx.media3.common.TrackSelectionOverride(
                                                    exoPlayer.currentTracks.groups[track.second].mediaTrackGroup,
                                                    track.third
                                                )
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                                    .setOverrideForType(override)
                                                    .build()
                                                showLangMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // ----------------------------------------------------
                        // 2. SETTINGS ICON BOX
                        // ----------------------------------------------------
                        Box {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = Color.White,
                                modifier = Modifier
                                    // Shrinks in portrait
                                    .size(if (isPortrait) 24.dp else 32.dp)
                                    .clickable {
                                        performHardVibration()
                                        showSettingsMenu = true
                                    }
                            )

                            DropdownMenu(
                                expanded = showSettingsMenu,
                                onDismissRequest = { showSettingsMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Audio Tracks", color = Color.White) },
                                    onClick = {
                                        val tracks = mutableListOf<Triple<String, Int, Int>>()
                                        val groups = exoPlayer.currentTracks.groups
                                        for (i in groups.indices) {
                                            val group = groups[i]
                                            if (group.type == C.TRACK_TYPE_AUDIO) {
                                                for (j in 0 until group.length) {
                                                    val format = group.mediaTrackGroup.getFormat(j)
                                                    val langName = format.language?.uppercase() ?: format.label ?: "AUDIO ${j+1}"
                                                    val codec = format.sampleMimeType?.substringAfter("/")?.uppercase() ?: ""
                                                    val channels = if (format.channelCount > 0) "${format.channelCount}ch" else ""
                                                    val fullName = listOf(langName, codec, channels).filter { it.isNotEmpty() }.joinToString(" • ")
                                                    tracks.add(Triple(fullName, i, j))
                                                }
                                            }
                                        }
                                        audioTracks = tracks
                                        showSettingsMenu = false
                                        showAudioTracksMenu = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Playback Speed", color = Color.White) },
                                    onClick = {
                                        showSettingsMenu = false
                                        showSpeedMenu = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Subtitle Size: " + when (subtitleSize) { 14 -> "Small"; 16 -> "Medium"; else -> "Large" }, color = Color.White) },
                                    onClick = {
                                        subtitleSize = when (subtitleSize) { 14 -> 16; 16 -> 20; else -> 14 }
                                        UserPreferences.saveSubtitleSize(context, subtitleSize)
                                    }
                                )
                            }

                            DropdownMenu(
                                expanded = showAudioTracksMenu,
                                onDismissRequest = { showAudioTracksMenu = false }
                            ) {
                                if (audioTracks.isEmpty()) {
                                    DropdownMenuItem(text = { Text("No Audio Tracks Found", color = Color.Gray) }, onClick = { showAudioTracksMenu = false })
                                } else {
                                    audioTracks.forEach { track ->
                                        DropdownMenuItem(
                                            text = { Text(track.first, color = Color.White) },
                                            onClick = {
                                                val override = androidx.media3.common.TrackSelectionOverride(
                                                    exoPlayer.currentTracks.groups[track.second].mediaTrackGroup,
                                                    track.third
                                                )
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                                    .setOverrideForType(override)
                                                    .build()
                                                showAudioTracksMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = showSpeedMenu,
                                onDismissRequest = { showSpeedMenu = false }
                            ) {
                                val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                speeds.forEach { speed ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${speed}x",
                                                color = if (playbackSpeed == speed) FluenSceneGreenSolid else Color.White,
                                                fontWeight = if (playbackSpeed == speed) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            playbackSpeed = speed
                                            exoPlayer.playbackParameters = PlaybackParameters(speed)
                                            showSpeedMenu = false
                                            performHardVibration()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = isDynamicSpeedActive && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            if (isPortrait) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .padding(bottom = 40.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val radius = 130.dp
                    dynamicSpeedLevels.forEachIndexed { index, speed ->
                        val isActive = index == currentDynamicSpeedIndex
                        val count = dynamicSpeedLevels.size

                        val startAngle = 180.0 * PI / 180.0
                        val endAngle = 0.0 * PI / 180.0
                        val angle = startAngle - (index.toDouble() / (count - 1)) * (startAngle - endAngle)

                        val xOffset = (cos(angle) * radius.value).dp
                        val yOffset = (-sin(angle) * radius.value).dp

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset(x = xOffset, y = yOffset)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${speed}x",
                                color = if (isActive) FluenSceneGreenSolid else Color.White,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                fontSize = if (isActive) 24.sp else 16.sp,
                                style = TextStyle(
                                    shadow = androidx.compose.ui.graphics.Shadow(
                                        color = Color.Black,
                                        offset = Offset(2f, 2f),
                                        blurRadius = 8f
                                    )
                                )
                            )
                        }
                    }
                    Text(
                        text = "Slide left/right to adjust",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 20.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                Box(modifier = Modifier
                    .align(Alignment.TopCenter)
                    .displayCutoutPadding()
                    .padding(top = 100.dp)
                    .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        dynamicSpeedLevels.forEachIndexed { index, speed ->
                            val isActive = index == currentDynamicSpeedIndex
                            Text(
                                text = "${speed}x",
                                color = if (isActive) FluenSceneGreenSolid else Color.Gray,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                fontSize = if (isActive) 22.sp else 16.sp
                            )
                        }
                    }
                }
            }
        }

        if (isScrubbingBar && seekPreviewBitmap != null) {
            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp).background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(16.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = seekPreviewBitmap!!.asImageBitmap(),
                        contentDescription = "Seek Preview",
                        modifier = Modifier.size(160.dp, 90.dp).clip(RoundedCornerShape(4.dp)).padding(bottom = 8.dp),
                        contentScale = ContentScale.Crop
                    )
                    Text("Seek: $scrubBarTimeString", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = Jakarta)
                }
            }
        }

        gestureIndicatorText?.let { text ->
            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp).background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(16.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (seekPreviewBitmap != null && isHorizontalSeeking) {
                        Image(
                            bitmap = seekPreviewBitmap!!.asImageBitmap(),
                            contentDescription = "Seek Preview",
                            modifier = Modifier.size(160.dp, 90.dp).clip(RoundedCornerShape(4.dp)).padding(bottom = 8.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text(text, style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = Jakarta)
                }
            }
        }

        val subtitleBottomPadding by animateDpAsState(
            targetValue = if (areControlsVisible && !isInPipMode) 90.dp else 40.dp
        )

        if (currentSubtitleText.isNotEmpty() && aiExplanationText == null && !isInPipMode && isSubtitleEnabled && !areControlsVisible) {
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = subtitleBottomPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!hasSeenSubTutorial) {
                    Text("Tap subtitles to translate & learn!", color = Color.Yellow, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp), fontFamily = Jakarta)
                }

                Text(
                    text = currentSubtitleText,
                    color = Color.White,
                    fontSize = subtitleSize.sp,
                    lineHeight = (subtitleSize * 1.35f).sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .background(color = Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp))
                        .padding(8.dp)
                        .clickable {
                            if (!hasSeenSubTutorial) {
                                UserPreferences.setSubTutorialSeen(context, userId)
                                hasSeenSubTutorial = true
                            }
                            exoPlayer.pause()
                            val line = currentSubtitleText
                            explainedLine = line
                            isPhraseSaved = PhraseStore.contains(context, userId, line)

                            coroutineScope.launch {
                                isThinking = true
                                try {
                                    val level = LearnerStore.local(context, userId).level
                                    aiExplanationText = getAiExplanation(context, userId, line, userRegion, level)
                                    insightIsError = false
                                    val stats = LearnerStore.recordTranslation(context, userId)
                                    if (stats.translations == 5L) UserPreferences.setShouldShowRateUs(context, userId, true)
                                } catch (e: AiException) {
                                    insightIsError = true
                                    aiExplanationText = e.message
                                } finally {
                                    isThinking = false
                                }
                            }
                        }
                )
            }
        }

        if (isThinking && !isInPipMode) {
            Text(
                text = "FluenScene AI is analyzing...",
                style = TextStyle(brush = FluenSceneGradient),
                fontWeight = FontWeight.Bold,
                fontFamily = Comfortaa,
                modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(8.dp)).padding(16.dp)
            )
        }

        if (aiExplanationText != null && !isInPipMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(brush = FluenSceneGradient)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0A10))
                    .padding(24.dp)
                    .widthIn(max = 400.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())
                ) {
                    Text("FLUENSCENE INSIGHT", style = TextStyle(brush = FluenSceneGradient), fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 2.sp, fontFamily = Comfortaa)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (!insightIsError) {
                        Text("\u201C${explainedLine.replace('\n', ' ')}\u201D", color = FluenSceneGreenSolid, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontFamily = Jakarta)
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    val cleanAiText = aiExplanationText!!.replace("*", "").replace("`", "").trim()

                    Text(text = cleanAiText, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 16.dp), fontFamily = Jakarta)

                    if (!insightIsError) Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        InsightAction(Icons.AutoMirrored.Filled.VolumeUp, "Listen") { speak(explainedLine, false) }
                        InsightAction(if (isPhraseSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd, if (isPhraseSaved) "Saved" else "Save") {
                            if (!isPhraseSaved) {
                                val source = exoPlayer.currentMediaItem?.localConfiguration?.uri?.let { displayName(context, it) }.orEmpty()
                                PhraseStore.add(context, userId, explainedLine, cleanAiText, source)
                                isPhraseSaved = true
                            }
                        }
                        InsightAction(Icons.Filled.Replay, "Replay line") {
                            aiExplanationText = null
                            exoPlayer.seekTo((lastCueStartMs - 300).coerceAtLeast(0L))
                            exoPlayer.play()
                        }
                    }

                    if (!insightIsError) Text("AI-generated explanations can occasionally be inaccurate or inappropriate.", color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 16.dp), fontFamily = Jakarta)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        if (!insightIsError && userId != GUEST_ID) TextButton(onClick = {
                            coroutineScope.launch {
                                try {
                                    val reportData = mapOf(
                                        "userId" to userId,
                                        "reportedAiText" to cleanAiText,
                                        "subtitleContext" to explainedLine,
                                        "timestamp" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                                    )
                                    db.collection("ai_reports").add(reportData).await()

                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "Report submitted to developers. Thank you.", Toast.LENGTH_LONG).show()
                                        aiExplanationText = null
                                        exoPlayer.play()
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "Network error. Could not send report.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report AI Response", tint = Color.Gray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Report", color = Color.Gray, fontSize = 12.sp, fontFamily = Jakarta)
                        }

                        Button(onClick = { aiExplanationText = null; exoPlayer.play() }, colors = ButtonDefaults.buttonColors(containerColor = Color.White)) {
                            Text("Resume Movie", color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = Jakarta)
                        }
                    }
                }
            }
        }
        playerError?.let { message ->
            AlertDialog(
                onDismissRequest = onDismissPlayer,
                title = { Text("Can't play this video", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = Comfortaa) },
                text = { Text(message, color = Color.White, fontFamily = Jakarta) },
                containerColor = Color(0xFF1E2924),
                confirmButton = { TextButton(onClick = onDismissPlayer) { Text("Close", color = FluenSceneGreenSolid, fontWeight = FontWeight.Bold, fontFamily = Jakarta) } }
            )
        }
    }
}

@Composable
private fun InsightAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = FluenSceneGreenSolid, modifier = Modifier.size(24.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontFamily = Jakarta)
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val m = (totalSeconds / 60) % 60
    val h = (totalSeconds / 3600)
    val s = totalSeconds % 60
    return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

fun extractSeekPreviewFrame(positionMs: Long, retriever: MediaMetadataRetriever, scope: kotlinx.coroutines.CoroutineScope, onResult: (Bitmap?) -> Unit) {
    scope.launch(Dispatchers.IO) {
        try {
            val frame = retriever.getFrameAtTime(positionMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            withContext(Dispatchers.Main) { onResult(frame) }
        } catch (e: Exception) { }
    }
}

suspend fun loadVideosFromStorage(context: Context): List<LocalVideo> = withContext(Dispatchers.IO) {
    val list = mutableListOf<LocalVideo>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL) else MediaStore.Video.Media.EXTERNAL_CONTENT_URI

    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.SIZE,
        MediaStore.Video.Media.BUCKET_DISPLAY_NAME
    )

    context.contentResolver.query(collection, projection, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
        val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
        val folderCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val name = cursor.getString(nameCol) ?: "Unknown"
            val dur = cursor.getLong(durCol)
            val size = cursor.getLong(sizeCol)
            val folder = cursor.getString(folderCol) ?: "Internal Storage"
            val uri = ContentUris.withAppendedId(collection, id)

            val durStr = if (dur > 0) {
                val s = (dur / 1000) % 60
                val m = (dur / (1000 * 60)) % 60
                val h = (dur / (1000 * 60 * 60))
                if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
            } else "00:00"

            val sizeStr = String.format("%.1f MB", size / (1024f * 1024f))
            list.add(LocalVideo(uri, name, durStr, sizeStr, folder, id))
        }
    }
    list
}

@Composable
fun VideoThumbnail(uri: Uri, videoId: Long, modifier: Modifier) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uri) {
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    bitmap = context.contentResolver.loadThumbnail(uri, android.util.Size(256, 256), null)
                } else {
                    @Suppress("DEPRECATION")
                    bitmap = MediaStore.Video.Thumbnails.getThumbnail(context.contentResolver, videoId, MediaStore.Video.Thumbnails.MINI_KIND, null)
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    if (bitmap != null) {
        Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Thumbnail", modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier = modifier.background(Color.DarkGray), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Gray)
        }
    }
}

/** Explaining the same line again costs nothing while the app stays open. */
private val insightCache = java.util.concurrent.ConcurrentHashMap<String, String>()

suspend fun getAiExplanation(context: Context, userId: String, subtitle: String, userRegion: String, fluency: Int): String {
    val cacheKey = "$fluency|$userRegion|$subtitle"
    insightCache[cacheKey]?.let { return it }

    val levelInstruction = when (fluency) {
        in 1..3 -> "CRITICAL: The user has low fluency. Use extremely basic vocabulary (A1-A2 level), very short sentences, and explain idioms literally. DO NOT overcomplicate."
        in 4..7 -> "The user has intermediate fluency (B1-B2 level). Provide a clear, natural explanation without being overly simplistic."
        else -> "The user has high fluency (C1-C2 level). Use advanced vocabulary, nuanced context, and explain the deep cultural or idiomatic structure."
    }
    val system = "You are an elite English language tutor built into a video player. The user is from $userRegion. Their fluency is $fluency out of 10. $levelInstruction \n\nCRITICAL OUTPUT FORMAT:\n1. English Explanation: Clean, direct context (under 3 short paragraphs).\n2. Native Translation: You MUST conclude with exactly two lines explaining the core meaning in the native regional language of $userRegion using its native script. Label it \"💡 Regional Context:\". Do NOT skip the native script translation."
    return AiEngine.chat(context, userId, "Explain this subtitle in context: \"$subtitle\"", system).also { insightCache[cacheKey] = it }
}

object UserPreferences {
    private const val PREFS_NAME = "FluenScenePrefs"

    // The key lives in its own file, which backup_rules.xml keeps out of cloud backups.
    private fun secrets(context: Context) = context.getSharedPreferences("FluenSceneSecrets", Context.MODE_PRIVATE)

    fun saveApiKey(context: Context, userId: String, apiKey: String) {
        secrets(context).edit().putString("api_key_$userId", apiKey.trim()).apply()
    }

    fun getApiKey(context: Context, userId: String): String {
        secrets(context).getString("api_key_$userId", null)?.let { return it }
        // Versions up to 1.0.10 kept it with the other preferences.
        val old = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = old.getString("api_key_$userId", null)?.trim() ?: return ""
        saveApiKey(context, userId, key)
        old.edit().remove("api_key_$userId").apply()
        return key
    }

    /** The learner has said they are an adult and agreed to send text and audio to Gemini. */
    fun isFreeAiOn(context: Context, userId: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean("free_ai_$userId", false)

    fun setFreeAiOn(context: Context, userId: String, on: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean("free_ai_$userId", on).apply()
    }

    fun getTodaysRecs(context: Context, userId: String): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return if (prefs.getLong("recs_day_$userId", -1L) == todayEpochDay()) prefs.getString("recs_$userId", "") ?: "" else ""
    }

    fun saveTodaysRecs(context: Context, userId: String, json: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong("recs_day_$userId", todayEpochDay()).putString("recs_$userId", json).apply()
    }

    fun getSubtitleSize(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt("subtitle_size", 16)

    fun saveSubtitleSize(context: Context, size: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt("subtitle_size", size).apply()
    }

    fun getSavedRegion(context: Context, userId: String): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString("user_region_$userId", "") ?: ""

    fun hasSeenSubTutorial(context: Context, userId: String): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean("sub_tutorial_seen_$userId", false)
    }

    fun setSubTutorialSeen(context: Context, userId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean("sub_tutorial_seen_$userId", true).apply()
    }

    fun clearLocalData(context: Context, userId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        prefs.all.keys.filter { it.contains(userId) }.forEach { key ->
            editor.remove(key)
        }
        editor.apply()
        secrets(context).edit().remove("api_key_$userId").apply()
        java.io.File(context.filesDir, "auto_subtitles").deleteRecursively()
    }

    fun saveRegion(context: Context, userId: String, region: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString("user_region_$userId", region).apply()
    }

    fun getUserRegion(context: Context, userId: String): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString("user_region_$userId", "Global / Neutral") ?: "Global / Neutral"
    }

    fun saveVideoPosition(context: Context, videoUri: String, positionMs: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong("pos_$videoUri", positionMs).apply()
    }

    fun getVideoPosition(context: Context, videoUri: String): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong("pos_$videoUri", 0L)
    }

    fun setShouldShowRateUs(context: Context, userId: String, show: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean("rate_us_$userId", show).apply()
    }

    fun shouldShowRateUs(context: Context, userId: String): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean("rate_us_$userId", false)
    }
}
// Paste this at the bottom of your file!
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp)
): Modifier = composed {
    this
        .clip(shape)
        // The translucent frosted glass base
        .background(
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.15f), // Light catching top-left
                    Color.White.copy(alpha = 0.03f)  // Fading out bottom-right
                )
            )
        )
        // The sharp Apple-style rim light (shiny edges)
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.6f), // Bright reflection top-left
                    Color.Transparent,              // No border in the middle
                    Color.White.copy(alpha = 0.2f)  // Subtle rebound light bottom-right
                )
            ),
            shape = shape
        )
}