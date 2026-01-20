package com.example.gymtracker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.os.Bundle
import android.view.MotionEvent
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.gymtracker.data.AppDatabase
import com.example.gymtracker.data.WorkoutEntry
import com.example.gymtracker.ui.theme.GymTrackerTheme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Screen {
    WORKOUT,
    WORKOUT_FORM,
    CAMERA,
    HISTORY,
    PHOTO,
    TUTORIALS,
    VIDEO,
    GYMS,
    GYM_PHOTO,
    PLANS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GymTrackerTheme {
                GymTrackerApp()
            }
        }
    }
}

@Composable
fun GymTrackerApp() {
    var currentScreen by remember { mutableStateOf(Screen.WORKOUT) }
    var selectedPhotoPath by remember { mutableStateOf<String?>(null) }
    var selectedVideoUrl by remember { mutableStateOf<String?>(null) }
    var selectedGymImageRes by remember { mutableStateOf<Int?>(null) }

    when (currentScreen) {
        Screen.WORKOUT -> WorkoutScreen(
            onOpenWorkoutForm = { currentScreen = Screen.WORKOUT_FORM },
            onFinishWorkout = { currentScreen = Screen.CAMERA },
            onHistory = { currentScreen = Screen.HISTORY },
            onTutorials = { currentScreen = Screen.TUTORIALS },
            onGyms = { currentScreen = Screen.GYMS },
            onPlans = { currentScreen = Screen.PLANS }
        )

        Screen.WORKOUT_FORM -> WorkoutFormScreen(onBack = { currentScreen = Screen.WORKOUT })

        Screen.CAMERA -> CameraScreen(onBack = { currentScreen = Screen.WORKOUT })

        Screen.HISTORY -> HistoryScreen(
            onBack = { currentScreen = Screen.WORKOUT },
            onOpenPhoto = { path ->
                selectedPhotoPath = path
                currentScreen = Screen.PHOTO
            }
        )

        Screen.PHOTO -> PhotoScreen(
            photoPath = selectedPhotoPath,
            onBack = { currentScreen = Screen.HISTORY }
        )

        Screen.TUTORIALS -> TutorialsScreen(
            onBack = { currentScreen = Screen.WORKOUT },
            onOpenVideo = { url ->
                selectedVideoUrl = url
                currentScreen = Screen.VIDEO
            }
        )

        Screen.VIDEO -> VideoScreen(
            videoUrl = selectedVideoUrl,
            onBack = { currentScreen = Screen.TUTORIALS }
        )

        Screen.GYMS -> GymsScreen(
            onBack = { currentScreen = Screen.WORKOUT },
            onOpenGymPhoto = { resId ->
                selectedGymImageRes = resId
                currentScreen = Screen.GYM_PHOTO
            }
        )

        Screen.GYM_PHOTO -> GymPhotoScreen(
            imageRes = selectedGymImageRes,
            onBack = { currentScreen = Screen.GYMS }
        )

        Screen.PLANS -> PlansScreen(onBack = { currentScreen = Screen.WORKOUT })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    onOpenWorkoutForm: () -> Unit,
    onFinishWorkout: () -> Unit,
    onHistory: () -> Unit,
    onTutorials: () -> Unit,
    onGyms: () -> Unit,
    onPlans: () -> Unit
) {
    val neonGreen = Color(0xFFB2FF00)
    val darkCard = Color(0xFF242424)

    val glowTransition = rememberInfiniteTransition(label = "neonGlow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    var bannerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { bannerVisible = true }

    val bannerAlpha by animateFloatAsState(
        targetValue = if (bannerVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 900),
        label = "bannerAlpha"
    )

    val bannerOffset by animateDpAsState(
        targetValue = if (bannerVisible) 0.dp else 40.dp,
        animationSpec = tween(durationMillis = 900),
        label = "bannerOffset"
    )

    var cardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardVisible = true }

    val cardAlpha by animateFloatAsState(
        targetValue = if (cardVisible) 1f else 0f,
        animationSpec = tween(700),
        label = "cardAlpha"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (cardVisible) 1f else 0.95f,
        animationSpec = tween(700),
        label = "cardScale"
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("GymTracker - Workout") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = "Antrenament de azi 💪",
                style = MaterialTheme.typography.headlineSmall,
                color = neonGreen.copy(alpha = glowAlpha),
                modifier = Modifier.shadow(
                    elevation = 20.dp,
                    ambientColor = neonGreen,
                    spotColor = neonGreen
                )
            )

            Text(
                text = "Monitorizează-ți seturile, pozele și sălile preferate.",
                style = MaterialTheme.typography.bodyMedium
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = bannerAlpha
                        translationY = bannerOffset.value
                    },
                colors = CardDefaults.cardColors(containerColor = Color.Black)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bodybuilder_home),
                    contentDescription = "Poză sală neon",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = cardAlpha
                        scaleX = cardScale
                        scaleY = cardScale
                    },
                colors = CardDefaults.cardColors(containerColor = darkCard)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        text = "Acțiuni rapide",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )

                    Button(
                        onClick = onOpenWorkoutForm,
                        modifier = Modifier.fillMaxWidth().bounceClick(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neonGreen,
                            contentColor = Color.Black
                        )
                    ) { Text("🏋️ Workout (seturi)") }

                    Button(
                        onClick = onFinishWorkout,
                        modifier = Modifier.fillMaxWidth().bounceClick(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neonGreen,
                            contentColor = Color.Black
                        )
                    ) { Text("📸 Poză după workout") }

                    Button(
                        onClick = onPlans,
                        modifier = Modifier.fillMaxWidth().bounceClick(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neonGreen,
                            contentColor = Color.Black
                        )
                    ) { Text("📅 Plan de antrenament") }

                    OutlinedButton(
                        onClick = onHistory,
                        modifier = Modifier.fillMaxWidth().bounceClick(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("📊 Vezi istoricul") }

                    OutlinedButton(
                        onClick = onTutorials,
                        modifier = Modifier.fillMaxWidth().bounceClick(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("🎥 Tutoriale exerciții") }

                    OutlinedButton(
                        onClick = onGyms,
                        modifier = Modifier.fillMaxWidth().bounceClick(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("🏠 Săli recomandate") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(onBack: () -> Unit) {
    val neonGreen = Color(0xFFB2FF00)
    val darkCard = Color(0xFF242424)

    data class PlanDay(val dayName: String, val focus: String, val exercises: List<String>)
    data class WorkoutPlan(val name: String, val description: String, val days: List<PlanDay>)

    val plans = remember {
        listOf(
            WorkoutPlan(
                name = "Push/Pull",
                description = "Split clasic în 3 zile – foarte bun pentru progres și volum.",
                days = listOf(
                    PlanDay(
                        "Ziua 1 – Push",
                        "Piept, umeri, triceps",
                        listOf(
                            "Bench Press – 4x6-8",
                            "Incline Dumbbell Press – 3x8-10",
                            "Shoulder Press – 3x8-10",
                            "Lateral Raises – 3x12-15",
                            "Triceps Pushdown – 3x10-12"
                        )
                    ),
                    PlanDay(
                        "Ziua 2 – Pull",
                        "Spate, biceps",
                        listOf(
                            "Pull-ups / Lat Pulldown – 4x6-10",
                            "Barbell Row – 4x6-8",
                            "Cable Row – 3x10-12",
                            "Face Pull – 3x12-15",
                            "Barbell / Dumbbell Curl – 3x10-12"
                        )
                    )
                )
            ),
            WorkoutPlan(
                name = "Upper",
                description = "4 zile pe săptămână – echilibru bun între volum și recuperare.",
                days = listOf(
                    PlanDay(
                        "Ziua 1 – Upper",
                        "Piept, spate, umeri, brațe",
                        listOf(
                            "Bench Press – 4x6-8",
                            "Barbell Row – 4x6-8",
                            "Incline Dumbbell Press – 3x8-10",
                            "Lat Pulldown – 3x8-10",
                            "Lateral Raises – 3x12-15",
                            "Triceps Pushdown – 3x10-12",
                            "Barbell Curl – 3x10-12"
                        )
                    ),
                    PlanDay(
                        "Ziua 3 – Upper (ușor)",
                        "Accent pe partea superioară, volum mai mare",
                        listOf(
                            "Incline Bench Press – 4x8-10",
                            "Cable Row – 4x10-12",
                            "Dumbbell Shoulder Press – 3x8-10",
                            "Lat Pulldown – 3x10-12",
                            "Lateral Raises – 3x15",
                            "Triceps Dips – 3x10-12",
                            "Hammer Curl – 3x10-12"
                        )
                    )
                )
            ),
            WorkoutPlan(
                name = "Full Body",
                description = "3 zile full body – perfect pentru începători sau perioade aglomerate.",
                days = listOf(
                    PlanDay(
                        "Ziua 1 – Full Body A",
                        "Accent pe mișcări compound grele",
                        listOf(
                            "Squat – 4x5-6",
                            "Bench Press – 4x5-6",
                            "Barbell Row – 4x6-8",
                            "Overhead Press – 3x6-8",
                            "Calf Raises – 3x12-15",
                            "Plank – 3x30 sec"
                        )
                    ),
                    PlanDay(
                        "Ziua 2 – Full Body B",
                        "Repetări moderate, focus pe control",
                        listOf(
                            "Deadlift – 3x5",
                            "Incline Dumbbell Press – 3x8-10",
                            "Lat Pulldown – 3x8-10",
                            "Dumbbell Shoulder Press – 3x8-10",
                            "Leg Press – 3x10-12",
                            "Hanging Leg Raises – 3x10-12"
                        )
                    ),
                    PlanDay(
                        "Ziua 3 – Full Body C",
                        "Volum mai mare, pompe și izolare",
                        listOf(
                            "Front Squat – 3x8-10",
                            "Dumbbell Bench Press – 3x10-12",
                            "Cable Row – 3x10-12",
                            "Lateral Raises – 3x15",
                            "Biceps Curl – 3x12-15",
                            "Triceps Pushdown – 3x12-15"
                        )
                    )
                )
            )
        )
    }

    var selectedIndex by remember { mutableStateOf(0) }
    val selectedPlan = plans[selectedIndex]

    Scaffold(
        topBar = { TopAppBar(title = { Text("Planuri de antrenament") }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Alege tipul de plan care ți se potrivește.", style = MaterialTheme.typography.bodyMedium)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                plans.forEachIndexed { index, plan ->
                    val isSelected = index == selectedIndex
                    Button(
                        onClick = { selectedIndex = index },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) neonGreen else Color.Transparent,
                            contentColor = if (isSelected) Color.Black else Color.White
                        ),
                        border = if (isSelected) null else ButtonDefaults.outlinedButtonBorder
                    ) { Text(plan.name, maxLines = 1) }
                }
            }

            Text(selectedPlan.description, style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(selectedPlan.days) { day ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = darkCard)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(day.dayName, style = MaterialTheme.typography.titleMedium, color = neonGreen)
                            Text(day.focus, style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                            Spacer(modifier = Modifier.height(4.dp))
                            day.exercises.forEach { ex -> Text("• $ex", color = Color.White) }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Înapoi la ecranul principal")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutFormScreen(onBack: () -> Unit) {
    val neonGreen = Color(0xFFB2FF00)
    val darkCard = Color(0xFF242424)

    var exercise by remember { mutableStateOf("") }
    var sets by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var observations by remember { mutableStateOf("") }

    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        val fine = res[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = fine || coarse
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Workout - seturi") }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = darkCard)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Completează setul", style = MaterialTheme.typography.titleMedium, color = Color.White)

                    OutlinedTextField(
                        value = exercise,
                        onValueChange = { exercise = it },
                        label = { Text("Exercițiu") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = sets,
                            onValueChange = { sets = it },
                            label = { Text("Serii") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reps,
                            onValueChange = { reps = it },
                            label = { Text("Reps/serie") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Greutate (kg)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = observations,
                        onValueChange = { observations = it },
                        label = { Text("Observații (opțional)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )

                    Button(
                        onClick = {
                            val setsInt = sets.toIntOrNull()
                            val repsInt = reps.toIntOrNull()
                            val weightFloat = weight.toFloatOrNull()

                            if (exercise.isBlank() || setsInt == null || repsInt == null || weightFloat == null) return@Button

                            val entry = WorkoutEntry(
                                exercise = exercise.trim(),
                                sets = setsInt,
                                reps = repsInt,
                                weightKg = weightFloat,
                                timestamp = System.currentTimeMillis(),
                                location = null,
                                photoPath = null,
                                observations = observations.takeIf { it.isNotBlank() }
                            )

                            exercise = ""
                            sets = ""
                            reps = ""
                            weight = ""
                            observations = ""

                            scope.launch {
                                val address = if (hasLocationPermission) {
                                    try {
                                        withTimeout(2000) { getCurrentAddress(context) }
                                    } catch (_: Exception) {
                                        null
                                    }
                                } else null

                                val finalEntry = entry.copy(location = address)

                                try {
                                    withContext(Dispatchers.IO) {
                                        db.workoutDao().insertWorkout(finalEntry)
                                    }
                                } catch (_: Exception) {
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neonGreen,
                            contentColor = Color.Black
                        )
                    ) { Text("Salvează setul") }
                }
            }

            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Înapoi la ecranul principal")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val db = remember { AppDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Poză după workout") }) }) { padding ->
        if (!hasPermission) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Ai nevoie de permisiunea camerei.")
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Permite camera")
                }
            }
        } else {
            val imageCaptureState = remember { mutableStateOf<ImageCapture?>(null) }

            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview: CameraPreview = CameraPreview.Builder().build()
                            val imageCapture = ImageCapture.Builder().build()
                            imageCaptureState.value = imageCapture
                            preview.setSurfaceProvider(previewView.surfaceProvider)

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageCapture
                                )
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    }
                )

                Button(
                    onClick = {
                        val imageCapture = imageCaptureState.value ?: return@Button
                        val photoFile = File(context.filesDir, "workout_${System.currentTimeMillis()}.jpg")
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                        imageCapture.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onError(exc: ImageCaptureException) {}

                                override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                db.workoutDao().insertWorkout(
                                                    WorkoutEntry(
                                                        exercise = "Poză după workout",
                                                        sets = 0,
                                                        reps = 0,
                                                        weightKg = 0f,
                                                        timestamp = System.currentTimeMillis(),
                                                        location = null,
                                                        photoPath = photoFile.absolutePath,
                                                        observations = null
                                                    )
                                                )
                                            }
                                        } catch (_: Exception) {
                                        }
                                    }
                                    onBack()
                                }
                            }
                        )
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp)
                ) { Text("Fă poză") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenPhoto: (String) -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val workoutsFlow = remember { db.workoutDao().getAllWorkouts() }
    val workouts by workoutsFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var editingId by remember { mutableStateOf<Long?>(null) }
    var editExercise by remember { mutableStateOf("") }
    var editSets by remember { mutableStateOf("") }
    var editReps by remember { mutableStateOf("") }
    var editWeight by remember { mutableStateOf("") }

    Scaffold(topBar = { TopAppBar(title = { Text("Istoric antrenamente") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (workouts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) { Text("Nu ai încă antrenamente salvate.") }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(workouts) { workout ->
                        val isEditing = editingId == workout.id

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!isEditing) {
                                    Text(
                                        text = "Exercițiu: \"${workout.exercise}\"",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text("${workout.sets} serii  •  ${workout.reps} reps  •  ${workout.weightKg} kg")
                                    Text(formatDate(workout.timestamp), style = MaterialTheme.typography.bodySmall)

                                    workout.location?.let {
                                        Text("Locație: $it", style = MaterialTheme.typography.bodySmall)
                                    }

                                    if (workout.photoPath != null) {
                                        TextButton(onClick = { onOpenPhoto(workout.photoPath!!) }) {
                                            Text("Vezi poza")
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = {
                                            editingId = workout.id
                                            editExercise = workout.exercise
                                            editSets = workout.sets.toString()
                                            editReps = workout.reps.toString()
                                            editWeight = workout.weightKg.toString()
                                        }) { Text("Editează") }

                                        TextButton(onClick = {
                                            scope.launch {
                                                try {
                                                    withContext(Dispatchers.IO) { db.workoutDao().deleteWorkout(workout) }
                                                } catch (_: Exception) {
                                                }
                                            }
                                        }) { Text("Șterge") }
                                    }
                                } else {
                                    Text("Editează setul", style = MaterialTheme.typography.titleMedium)

                                    OutlinedTextField(
                                        value = editExercise,
                                        onValueChange = { editExercise = it },
                                        label = { Text("Exercițiu") },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = editSets,
                                            onValueChange = { editSets = it },
                                            label = { Text("Serii") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = editReps,
                                            onValueChange = { editReps = it },
                                            label = { Text("Reps/serie") },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = editWeight,
                                        onValueChange = { editWeight = it },
                                        label = { Text("Greutate (kg)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = {
                                            val setsInt = editSets.toIntOrNull()
                                            val repsInt = editReps.toIntOrNull()
                                            val weightFloat = editWeight.toFloatOrNull()

                                            if (editExercise.isBlank() || setsInt == null || repsInt == null || weightFloat == null) return@Button

                                            scope.launch {
                                                try {
                                                    withContext(Dispatchers.IO) {
                                                        db.workoutDao().updateWorkout(
                                                            workout.copy(
                                                                exercise = editExercise.trim(),
                                                                sets = setsInt,
                                                                reps = repsInt,
                                                                weightKg = weightFloat
                                                            )
                                                        )
                                                    }
                                                    editingId = null
                                                } catch (_: Exception) {
                                                }
                                            }
                                        }) { Text("Salvează") }

                                        OutlinedButton(onClick = { editingId = null }) { Text("Renunță") }
                                    }

                                    if (workout.photoPath != null) {
                                        TextButton(onClick = { onOpenPhoto(workout.photoPath!!) }) {
                                            Text("Vezi poza")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Înapoi la workout") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoScreen(photoPath: String?, onBack: () -> Unit) {
    val bitmap = remember(photoPath) { photoPath?.let { BitmapFactory.decodeFile(it) } }

    Scaffold(topBar = { TopAppBar(title = { Text("Poză workout") }) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Poză workout",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text("Nu am putut încărca poza.")
                }
            }

            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Înapoi la istoric")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorialsScreen(onBack: () -> Unit, onOpenVideo: (String) -> Unit) {
    data class ExerciseTutorial(val name: String, val description: String, val youtubeUrl: String)

    val tutorials = listOf(
        ExerciseTutorial("Squat", "Exercițiu de bază pentru picioare și fesieri.", "https://www.youtube.com/watch?v=YaXPRqUwItQ"),
        ExerciseTutorial("Bench Press", "Împins la piept cu bara, pentru piept și triceps.", "https://www.youtube.com/watch?v=rT7DgCr-3pg"),
        ExerciseTutorial("Deadlift", "Exercițiu compound pentru spate, fesieri și picioare.", "https://www.youtube.com/watch?v=op9kVnSso6Q"),
        ExerciseTutorial("Pull-ups", "Tracțiuni pentru spate și biceps.", "https://www.youtube.com/watch?v=eGo4IYlbE5g"),
        ExerciseTutorial("Plank", "Exercițiu isometric pentru abdomen și core.", "https://www.youtube.com/watch?v=pSHjTRCQxIw")
    )

    Scaffold(topBar = { TopAppBar(title = { Text("Tutoriale exerciții") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tutorials) { tut ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(tut.name, style = MaterialTheme.typography.titleMedium)
                            Text(tut.description)
                            TextButton(onClick = { onOpenVideo(tut.youtubeUrl) }) { Text("Vezi video pe YouTube") }
                        }
                    }
                }
            }

            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Înapoi la workout") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoScreen(videoUrl: String?, onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Video YouTube") }) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (videoUrl != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                webViewClient = WebViewClient()
                                loadUrl(videoUrl)
                            }
                        },
                        update = { it.loadUrl(videoUrl) }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Nu am niciun link de video.")
                    }
                }
            }

            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Înapoi la tutoriale")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymsScreen(onBack: () -> Unit, onOpenGymPhoto: (Int) -> Unit) {
    data class GymInfo(val name: String, val city: String, val address: String, val imageRes: Int)

    val gyms = listOf(
        GymInfo("SmartFit 1", "Timișoara", "Str. 1 Decembrie 1918 nr. 1", R.drawable.gym_smartfit1_tm),
        GymInfo("SmartFit 2", "Timișoara", "Calea Aradului nr. 56", R.drawable.gym_smartfit2_tm),
        GymInfo("NEXTFIT", "Timișoara", "Calea Aradului nr. 95", R.drawable.gym_nextfit_tm),
        GymInfo("GymOne 5", "Timișoara", "Calea Buziașului 11A", R.drawable.gym_one5_tm),
        GymInfo("Stay Fit Academy", "București", "Șos. Olteniței 87-99", R.drawable.gym_stayfit_academy_buc),
        GymInfo("World Class AFI", "București", "AFI Cotroceni, B-dul Vasile Milea 4", R.drawable.gym_worldclass_afi_buc),
        GymInfo("World Class Promenada", "București", "Mall Promenada, Șos. Pipera 2", R.drawable.gym_worldclass_promenada_buc),
        GymInfo("The Gym", "Cluj-Napoca", "Str. Horea nr. 33", R.drawable.gym_the_gym_cj),
        GymInfo("Moving Express", "Cluj-Napoca", "Str. Constantin Brâncuși 117", R.drawable.gym_moving_express_cj),
        GymInfo("World Class Iulius", "Cluj-Napoca", "Iulius Mall Cluj, Str. Alexandru Vaida-Voevod 53B", R.drawable.gym_worldclass_iulius_cj)
    )

    Scaffold(topBar = { TopAppBar(title = { Text("Săli recomandate") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Săli recomandate", style = MaterialTheme.typography.titleMedium)

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(gyms) { gym ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = gym.imageRes),
                                contentDescription = gym.name,
                                modifier = Modifier.size(72.dp),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(gym.name, style = MaterialTheme.typography.titleMedium)
                                Text("Oraș: ${gym.city}")
                                Text("Adresă: ${gym.address}")
                                TextButton(onClick = { onOpenGymPhoto(gym.imageRes) }) { Text("Vezi poza sălii") }
                            }
                        }
                    }
                }
            }

            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Înapoi la workout") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymPhotoScreen(imageRes: Int?, onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Poză sală") }) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (imageRes != null) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = "Poză sală",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("Nu am putut încărca poza.")
                }
            }

            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Înapoi la săli")
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private suspend fun getCurrentAddress(context: Context): String? {
    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) return null

    val fused = LocationServices.getFusedLocationProviderClient(context)

    val loc = try {
        fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
    } catch (_: Exception) {
        null
    } ?: return null

    return withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale("ro", "RO"))
            geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                ?.firstOrNull()
                ?.getAddressLine(0)
        } catch (_: Exception) {
            null
        }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
fun Modifier.bounceClick(): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bounceScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInteropFilter {
            when (it.action) {
                MotionEvent.ACTION_DOWN -> pressed = true
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> pressed = false
            }
            false
        }
}

@Preview(showBackground = true)
@Composable
fun GymTrackerPreview() {
    GymTrackerTheme { GymTrackerApp() }
}
