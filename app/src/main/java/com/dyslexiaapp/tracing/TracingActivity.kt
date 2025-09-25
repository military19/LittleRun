package com.dyslexiaapp.tracing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.dyslexiaapp.audio.AudioManager
import com.dyslexiaapp.database.ContentRepository
import com.dyslexiaapp.database.DatabaseHelper
import com.dyslexiaapp.models.*
import com.dyslexiaapp.ui.theme.DyslexiaAppTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class TracingActivity : ComponentActivity() {

    private lateinit var contentRepository: ContentRepository
    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var audioManager: AudioManager
    private var currentCategory: String = "letters"
    private var currentLevelState: MutableState<Level?> = mutableStateOf(null)
    private var currentContentIndexState: MutableState<Int> = mutableStateOf(0)
    private var currentContentState: MutableState<TracingContent?> = mutableStateOf(null)

    private val currentLevel by currentLevelState
    private val currentContentIndex by currentContentIndexState
    private val currentContent by currentContentState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        currentCategory = intent.getStringExtra("category") ?: "letters"
        contentRepository = ContentRepository(this)
        databaseHelper = DatabaseHelper(this)
        audioManager = AudioManager(this)

        lifecycleScope.launch {
            audioManager.preloadSounds()
            audioManager.playBackgroundMusic()
            contentRepository.initializeContent()
            loadLevelForCategory()
            setContent { TracingScreen() }
        }
    }

    private suspend fun loadLevelForCategory() {
        val category = when (currentCategory) {
            "letters" -> ContentCategory.LETTERS_UPPERCASE
            "numbers" -> ContentCategory.NUMBERS
            "words" -> ContentCategory.WORDS
            else -> ContentCategory.LETTERS_UPPERCASE
        }
        val level = contentRepository.getLevelById(
            when (category) {
                ContentCategory.LETTERS_UPPERCASE -> 1
                ContentCategory.NUMBERS -> 3
                ContentCategory.WORDS -> 4
                else -> 1
            }
        )
        currentLevelState.value = level
        currentContentIndexState.value = 0
        currentContentState.value = level?.content?.firstOrNull()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun TierMessage(score: Int): String = when {
        score >= 70 -> "Awesome! 🎉"
        score >= 50 -> "Great job! 😊"
        score >= 25 -> "Nice work! 👍"
        score >= 15 -> "Good start! 😀"
        else -> "Keep trying! 💪"
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun TracingScreen() {
        var tracingProgress by remember { mutableStateOf(0f) }
        var isCompleted by remember { mutableStateOf(false) }
        var showSuccess by remember { mutableStateOf(false) }
        var attempts by remember { mutableStateOf(0) }
        val currentTracingView = remember { mutableStateOf<TracingView?>(null) }

        DyslexiaAppTheme {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = currentLevel?.name ?: "Tracing",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF2196F3))
                    )
                }
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Progress: ${(tracingProgress * 100).toInt()}%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1976D2)
                            )
                            LinearProgressIndicator(
                                progress = tracingProgress,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .background(Color(0xFFF5F5F5)),
                        contentAlignment = Alignment.Center
                    ) {
                        currentContent?.let { content ->
                            val textFontSize = when (content.category) {
                                ContentCategory.WORDS -> {
                                    // Dynamic font size for words to avoid overlapping
                                    val defaultSize = 160.sp
                                    val maxWordLengthForDefault = 5 // Arbitrary threshold
                                    if (content.character.length > maxWordLengthForDefault) {
                                        val reductionPerCharValue = 10f // Use float for arithmetic
                                        val charsOverMax = (content.character.length - maxWordLengthForDefault).toFloat()
                                        val calculatedReduction = charsOverMax * reductionPerCharValue

                                        val minFontSizeValue = 60f // Minimum font size as float
                                        val defaultFontSizeValue = defaultSize.value
                                        val resultFontSizeValue = (defaultFontSizeValue - calculatedReduction).coerceAtLeast(minFontSizeValue)
                                        resultFontSizeValue.sp
                                    } else {
                                        defaultSize
                                    }
                                }
                                else -> 160.sp
                            }

                            Text(
                                text = content.character,
                                fontSize = textFontSize,
                                fontWeight = FontWeight.Bold,
                                color = Color(0x332196F3), // faint character backdrop
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = if (content.category == ContentCategory.WORDS) 2 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxSize(),
                                factory = { context ->
                                    TracingView(context).apply {
                                        currentTracingView.value = this
                                        setTracingPath(content.tracingPath, content.character)
                                        setCompletionThreshold(0.9f)
                                        setExtraToleranceMargin(30f)
                                        setShowGuides(false) // Disable dotted guides
                                        setShowUserStroke(true) // Enable user's trace
                                        val encouragementPlayed = mutableSetOf<Int>()
                                        setOnTracingProgress { progress ->
                                            tracingProgress = progress
                                            val progressInt = (progress * 100).toInt()
                                            when (progressInt) {
                                                in 25..29 -> if (25 !in encouragementPlayed) { lifecycleScope.launch { audioManager.playEncouragementSound() }; encouragementPlayed.add(25) }
                                                in 50..54 -> if (50 !in encouragementPlayed) { lifecycleScope.launch { audioManager.playEncouragementSound() }; encouragementPlayed.add(50) }
                                                in 75..79 -> if (75 !in encouragementPlayed) { lifecycleScope.launch { audioManager.playEncouragementSound() }; encouragementPlayed.add(75) }
                                            }
                                        }
                                        setOnTracingComplete {
                                            isCompleted = true
                                            showSuccess = true
                                            attempts += 1
                                            val score = (tracingProgress * 100).toInt()
                                            lifecycleScope.launch {
                                                audioManager.speakWord(content.character)
                                                delay(500L) // Short delay before success sound
                                                audioManager.playSuccessSound()
                                                val progress = UserProgress(
                                                    levelId = currentLevel?.id ?: 1,
                                                    activityType = currentCategory,
                                                    activityIdentifier = content.character,
                                                    score = score,
                                                    attempts = attempts,
                                                    accuracy = tracingProgress * 100f,
                                                    isCompleted = score >= 15
                                                )
                                                val db = databaseHelper.getDatabase()
                                                db.userProgressDao().insertProgress(progress)
                                                databaseHelper.checkAndUnlockAchievements()

                                                // Auto-advance after a short delay
                                                delay(1500L) // 1.5-second delay before moving to next item/level
                                                currentLevel?.let { level ->
                                                    if (currentContentIndex < level.content.size - 1) {
                                                        currentContentIndexState.value++
                                                        currentContentState.value = level.content[currentContentIndexState.value]
                                                        // Reset tracing view for the new content
                                                        currentTracingView.value?.resetTracing()
                                                        tracingProgress = 0f
                                                        isCompleted = false
                                                        showSuccess = false
                                                    } else {
                                                        // End of level reached - check for next level unlock
                                                        val progressList = db.userProgressDao().getProgressByLevel(level.id)
                                                        val avg = progressList.map { it.score }.ifEmpty { listOf(0) }.average()
                                                        val canAdvance = avg > 40.0

                                                        if (canAdvance) {
                                                            val nextLevel = contentRepository.getLevelById(level.id + 1)
                                                            if (nextLevel != null) {
                                                                currentLevelState.value = nextLevel
                                                                currentContentIndexState.value = 0
                                                                currentContentState.value = nextLevel.content.firstOrNull()
                                                                audioManager.speakWord("Starting next level!")
                                                            } else {
                                                                audioManager.speakWord("You completed all levels!")
                                                                finish() // All levels completed, go back to main menu
                                                            }
                                                        } else {
                                                            audioManager.speakWord("Keep practicing to unlock the next level!")
                                                            // Reset to first item of current level for practice
                                                            currentContentIndexState.value = 0
                                                            currentContentState.value = currentLevel?.content?.firstOrNull()
                                                        }
                                                        currentTracingView.value?.resetTracing()
                                                        tracingProgress = 0f
                                                        isCompleted = false
                                                        showSuccess = false
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    if (showSuccess) {
                        val score = (tracingProgress * 100).toInt()
                        val tierText = TierMessage(score)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$tierText",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Accuracy: $score%",
                                    fontSize = 16.sp,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
