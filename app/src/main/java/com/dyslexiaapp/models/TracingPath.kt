package com.dyslexiaapp.models

import android.graphics.PointF
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Data class representing a tracing path for letters, numbers, or words
 * Contains the points that define the path and tolerance settings
 */
data class TracingPath(
    val points: List<PointF>,
    val strokeWidth: Float = 20f,
    val toleranceRadius: Float = 60f,
    val pathType: PathType = PathType.LETTER
)

enum class PathType {
    LETTER,
    NUMBER,
    WORD
}

/**
 * Data class for tracing content items
 */
data class TracingContent(
    val id: String,
    val character: String,
    val audioFile: String? = null,
    val tracingPath: TracingPath,
    val difficulty: Int = 1,
    val category: ContentCategory = ContentCategory.LETTERS_UPPERCASE
)

enum class ContentCategory {
    LETTERS_UPPERCASE,
    LETTERS_LOWERCASE,
    NUMBERS,
    WORDS
}

/**
 * Data class for level progression
 */
data class Level(
    val id: Int,
    val name: String,
    val description: String,
    val content: List<TracingContent>,
    val unlocked: Boolean = false,
    val completed: Boolean = false
)

/**
 * Data class for user progress tracking
 */
@Entity(tableName = "user_progress")
data class UserProgress(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String = "default_user",
    val levelId: Int,
    val activityType: String,
    val activityIdentifier: String,
    val completedAt: Long = System.currentTimeMillis(),
    val score: Int = 0,
    val attempts: Int = 1,
    val accuracy: Float = 0f,
    val isCompleted: Boolean = false
)

/**
 * Data class for achievements
 */
@Entity(tableName = "achievements")
data class Achievement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String,
    val iconRes: Int,
    val unlockedAt: Long? = null,
    val unlocked: Boolean = false
)
