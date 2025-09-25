package com.dyslexiaapp.database

import android.content.Context
import android.graphics.PointF
import com.dyslexiaapp.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/**
 * Repository for managing tracing content (letters, numbers, words)
 * Loads content from JSON files and provides structured access
 */
class ContentRepository(private val context: Context) {

    private val levels = mutableListOf<Level>()
    private val contentCache = mutableMapOf<String, TracingContent>()

    /**
     * Initialize content from JSON files
     */
    suspend fun initializeContent() = withContext(Dispatchers.IO) {
        try {
            loadContentFromJson("data/content_data.json")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadContentFromJson(fileName: String) {
        val jsonString: String
        try {
            jsonString = context.assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (ioException: IOException) {
            ioException.printStackTrace()
            return
        }

        val jsonObject = JSONObject(jsonString)
        val levelsArray = jsonObject.getJSONArray("levels")

        for (i in 0 until levelsArray.length()) {
            val levelObject = levelsArray.getJSONObject(i)
            val levelId = levelObject.getInt("id")
            val levelName = levelObject.getString("name")
            val levelDescription = levelObject.getString("description")
            val contentArray = levelObject.getJSONArray("content")

            val tracingContentList = mutableListOf<TracingContent>()
            for (j in 0 until contentArray.length()) {
                val contentObject = contentArray.getJSONObject(j)
                val id = contentObject.getString("id")
                val character = contentObject.getString("character")
                val audioFile = contentObject.optString("audioFile", null)
                val tracingData = contentObject.getString("tracingData")
                val difficulty = contentObject.getInt("difficulty")
                val category = ContentCategory.valueOf(contentObject.getString("category"))

                val tracingPath = parseTracingData(tracingData, category)
                val content = TracingContent(
                    id = id,
                    character = character,
                    audioFile = audioFile,
                    tracingPath = tracingPath,
                    difficulty = difficulty,
                    category = category
                )
                tracingContentList.add(content)
                contentCache[content.id] = content
            }
            levels.add(Level(levelId, levelName, levelDescription, tracingContentList))
        }
    }

    private fun parseTracingData(tracingData: String, category: ContentCategory): TracingPath {
        val points = mutableListOf<PointF>()
        val commands = tracingData.split(" ")
        for (command in commands) {
            if (command.startsWith("M") || command.startsWith("L")) {
                val coords = command.substring(1).split(",")
                if (coords.size == 2) {
                    val x = coords[0].toFloat()
                    val y = coords[1].toFloat()
                    points.add(PointF(x, y))
                }
            } else if (command.startsWith("W")) { // Custom command for words
                // For words, we'll create a simplified path to represent the general area
                // The actual rendering is done by the Text composable
                val wordWidth = 300f // Placeholder width for words
                val wordHeight = 100f // Placeholder height for words
                points.add(PointF(50f, 100f)) // Start point
                points.add(PointF(50f + wordWidth, 100f)) // End point
            }
        }
        val pathType = when (category) {
            ContentCategory.LETTERS_UPPERCASE, ContentCategory.LETTERS_LOWERCASE -> PathType.LETTER
            ContentCategory.NUMBERS -> PathType.NUMBER
            ContentCategory.WORDS -> PathType.WORD
        }
        return TracingPath(points, 20f, 60f, pathType)
    }

    /**
     * Get all available levels
     */
    fun getAllLevels(): List<Level> = levels.toList()

    /**
     * Get level by ID
     */
    fun getLevelById(id: Int): Level? = levels.find { it.id == id }

    /**
     * Get content by ID
     */
    fun getContentById(id: String): TracingContent? = contentCache[id]

    /**
     * Get content by category
     */
    fun getContentByCategory(category: ContentCategory): List<TracingContent> {
        return contentCache.values.filter { it.category == category }
    }

    /**
     * Get content by difficulty
     */
    fun getContentByDifficulty(difficulty: Int): List<TracingContent> {
        return contentCache.values.filter { it.difficulty == difficulty }
    }

    /**
     * Get random content for practice
     */
    fun getRandomContent(category: ContentCategory? = null): TracingContent? {
        val filteredContent = if (category != null) {
            getContentByCategory(category)
        } else {
            contentCache.values.toList()
        }
        return filteredContent.randomOrNull()
    }
}
