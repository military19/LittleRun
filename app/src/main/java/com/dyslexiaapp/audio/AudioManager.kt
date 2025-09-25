package com.dyslexiaapp.audio

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

/**
 * Audio manager for handling sound effects, letter/number sounds, and text-to-speech
 * Provides dyslexia-friendly audio feedback for tracing activities
 */
class AudioManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var mediaPlayer: MediaPlayer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsInitialized = false
    private var isSoundEnabled = true
    private var isMusicEnabled = true

    private val successPhrases = listOf(
        "Great job!", "Awesome!", "Keep going!", "Keep it up!", "You are doing great!",
        "Fantastic!", "Superb!", "Well done!", "Excellent!", "Amazing!"
    )

    private val encouragementPhrases = listOf(
        "Almost there!", "You're doing well!", "Keep going!", "Nice start!", "Don't give up!"
    )

    // Sound effect pool for better performance
    private val soundPool = mutableMapOf<String, MediaPlayer>()

    init {
        initializeTextToSpeech()
    }

    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.US)
            isTtsInitialized = result != TextToSpeech.LANG_MISSING_DATA && 
                              result != TextToSpeech.LANG_NOT_SUPPORTED
            
            if (isTtsInitialized) {
                // Configure TTS for dyslexia-friendly speech
                textToSpeech?.setSpeechRate(0.8f) // Slower speech rate
                textToSpeech?.setPitch(1.0f) // Normal pitch
            }
        }
    }

    /**
     * Play letter or number sound
     */
    suspend fun playLetterSound(letter: String) = withContext(Dispatchers.IO) {
        if (!isSoundEnabled) return@withContext
        
        try {
            val fileName = "letter_${letter.lowercase()}.mp3"
            playSoundFromAssets(fileName)
        } catch (e: Exception) {
            Log.e("AudioManager", "Error playing letter sound: ${e.message}")
        }
    }

    /**
     * Play number sound
     */
    suspend fun playNumberSound(number: String) = withContext(Dispatchers.IO) {
        if (!isSoundEnabled) return@withContext
        
        try {
            val fileName = "number_$number.mp3"
            playSoundFromAssets(fileName)
        } catch (e: Exception) {
            Log.e("AudioManager", "Error playing number sound: ${e.message}")
        }
    }

    /**
     * Speak word using text-to-speech
     */
    suspend fun speakWord(word: String) = withContext(Dispatchers.Main) {
        if (!isSoundEnabled || !isTtsInitialized) return@withContext
        
        try {
            textToSpeech?.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
        } catch (e: Exception) {
            Log.e("AudioManager", "Error speaking word: ${e.message}")
        }
    }

    /**
     * Play success sound effect
     */
    suspend fun playSuccessSound() = withContext(Dispatchers.Main) {
        if (!isSoundEnabled || !isTtsInitialized) return@withContext
        
        try {
            val randomPhrase = successPhrases.random()
            speakWord(randomPhrase)
        } catch (e: Exception) {
            Log.e("AudioManager", "Error speaking success phrase: ${e.message}")
        }
    }

    /**
     * Play encouragement sound during tracing
     */
    suspend fun playEncouragementSound() = withContext(Dispatchers.Main) {
        if (!isSoundEnabled || !isTtsInitialized) return@withContext

        try {
            val randomPhrase = encouragementPhrases.random()
            speakWord(randomPhrase)
        } catch (e: Exception) {
            Log.e("AudioManager", "Error speaking encouragement phrase: ${e.message}")
        }
    }

    /**
     * Play error sound effect
     */
    suspend fun playErrorSound() = withContext(Dispatchers.IO) {
        if (!isSoundEnabled) return@withContext
        
        try {
            playSoundFromAssets("error.mp3")
        } catch (e: Exception) {
            Log.e("AudioManager", "Error playing error sound: ${e.message}")
        }
    }

    /**
     * Play celebration sound for level completion
     */
    suspend fun playCelebrationSound() = withContext(Dispatchers.IO) {
        if (!isSoundEnabled) return@withContext
        
        try {
            playSoundFromAssets("celebration.mp3")
        } catch (e: Exception) {
            Log.e("AudioManager", "Error playing celebration sound: ${e.message}")
        }
    }

    /**
     * Play background music
     */
    suspend fun playBackgroundMusic() = withContext(Dispatchers.IO) {
        if (!isMusicEnabled) return@withContext
        
        try {
            playSoundFromAssets("background_music.mp3", loop = true)
        } catch (e: Exception) {
            Log.e("AudioManager", "Error playing background music: ${e.message}")
        }
    }

    private suspend fun playSoundFromAssets(fileName: String, loop: Boolean = false) = withContext(Dispatchers.IO) {
        try {
            // Stop current media player
            mediaPlayer?.release()
            
            // Create new media player
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context.assets.openFd(fileName).apply {
                    setDataSource(fileDescriptor, startOffset, length)
                })
                isLooping = loop
                setOnCompletionListener {
                    it.release()
                }
                setOnErrorListener { _, _, _ ->
                    release()
                    true
                }
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e("AudioManager", "Error playing sound from assets: ${e.message}")
            // Fallback: try to play a system sound or use TTS
            if (fileName.contains("success")) {
                speakWord("Great job!")
            } else if (fileName.contains("error")) {
                speakWord("Try again")
            }
        }
    }

    /**
     * Preload commonly used sounds for better performance
     */
    suspend fun preloadSounds() = withContext(Dispatchers.IO) {
        val commonSounds = listOf(
            "success.mp3", "error.mp3", "celebration.mp3"
        )
        
        commonSounds.forEach { soundFile ->
            try {
                val mediaPlayer = MediaPlayer().apply {
                    setDataSource(context.assets.openFd(soundFile).apply {
                        setDataSource(fileDescriptor, startOffset, length)
                    })
                    prepare()
                }
                soundPool[soundFile] = mediaPlayer
            } catch (e: Exception) {
                Log.e("AudioManager", "Error preloading sound $soundFile: ${e.message}")
            }
        }
    }

    /**
     * Stop all audio playback
     */
    fun stopAllAudio() {
        mediaPlayer?.release()
        mediaPlayer = null
        
        textToSpeech?.stop()
        
        soundPool.values.forEach { it.release() }
        soundPool.clear()
    }

    /**
     * Enable or disable sound effects
     */
    fun setSoundEnabled(enabled: Boolean) {
        isSoundEnabled = enabled
        if (!enabled) {
            stopAllAudio()
        }
    }

    /**
     * Enable or disable background music
     */
    fun setMusicEnabled(enabled: Boolean) {
        isMusicEnabled = enabled
        if (!enabled) {
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    /**
     * Check if sound is enabled
     */
    fun isSoundEnabled(): Boolean = isSoundEnabled

    /**
     * Check if music is enabled
     */
    fun isMusicEnabled(): Boolean = isMusicEnabled

    /**
     * Clean up resources
     */
    fun cleanup() {
        stopAllAudio()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
