package com.dyslexiaapp.utils

import android.content.Context
import android.graphics.PointF
import android.util.DisplayMetrics
import android.view.WindowManager

/**
 * Utility functions for the dyslexia tracing app
 */
object AppUtils {

    /**
     * Convert density-independent pixels to pixels
     */
    fun dpToPx(context: Context, dp: Float): Float {
        val density = context.resources.displayMetrics.density
        return dp * density
    }

    /**
     * Convert pixels to density-independent pixels
     */
    fun pxToDp(context: Context, px: Float): Float {
        val density = context.resources.displayMetrics.density
        return px / density
    }

    /**
     * Get screen dimensions
     */
    fun getScreenDimensions(context: Context): Pair<Int, Int> {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        return Pair(displayMetrics.widthPixels, displayMetrics.heightPixels)
    }

    /**
     * Scale points based on screen size
     */
    fun scalePointsForScreen(points: List<PointF>, screenWidth: Int, screenHeight: Int): List<PointF> {
        val scaleX = screenWidth / 200f // Assuming original width is 200
        val scaleY = screenHeight / 200f // Assuming original height is 200
        
        return points.map { point ->
            PointF(point.x * scaleX, point.y * scaleY)
        }
    }

    /**
     * Calculate distance between two points
     */
    fun calculateDistance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    /**
     * Check if a point is within tolerance of another point
     */
    fun isWithinTolerance(
        x1: Float, y1: Float, 
        x2: Float, y2: Float, 
        tolerance: Float
    ): Boolean {
        return calculateDistance(x1, y1, x2, y2) <= tolerance
    }

    /**
     * Format time duration in a user-friendly way
     */
    fun formatDuration(milliseconds: Long): String {
        val seconds = milliseconds / 1000
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        
        return if (minutes > 0) {
            "${minutes}m ${remainingSeconds}s"
        } else {
            "${remainingSeconds}s"
        }
    }

    /**
     * Calculate accuracy percentage
     */
    fun calculateAccuracy(correctPoints: Int, totalPoints: Int): Float {
        return if (totalPoints > 0) {
            (correctPoints.toFloat() / totalPoints.toFloat()) * 100f
        } else {
            0f
        }
    }

    /**
     * Get difficulty description
     */
    fun getDifficultyDescription(difficulty: Int): String {
        return when (difficulty) {
            1 -> "Easy"
            2 -> "Medium"
            3 -> "Hard"
            4 -> "Expert"
            else -> "Unknown"
        }
    }

    /**
     * Validate email format (for future user accounts)
     */
    fun isValidEmail(email: String): Boolean {
        val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
        return emailRegex.matches(email)
    }

    /**
     * Generate a simple hash for content IDs
     */
    fun generateContentId(category: String, character: String): String {
        return "${category}_${character}".lowercase().replace(" ", "_")
    }
}
