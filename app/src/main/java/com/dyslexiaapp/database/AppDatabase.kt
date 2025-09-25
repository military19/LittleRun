package com.dyslexiaapp.database

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dyslexiaapp.models.UserProgress
import com.dyslexiaapp.models.Achievement

/**
 * Room database for storing user progress and achievements
 */
@Database(
    entities = [UserProgress::class, Achievement::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProgressDao(): UserProgressDao
    abstract fun achievementDao(): AchievementDao
}

/**
 * Data Access Object for user progress
 */
@Dao
interface UserProgressDao {
    @Query("SELECT * FROM user_progress ORDER BY completedAt DESC")
    suspend fun getAllProgress(): List<UserProgress>

    @Query("SELECT * FROM user_progress WHERE levelId = :levelId")
    suspend fun getProgressByLevel(levelId: Int): List<UserProgress>

    @Query("SELECT * FROM user_progress WHERE activityIdentifier = :character")
    suspend fun getProgressByCharacter(character: String): List<UserProgress>

    @Query("SELECT AVG(accuracy) FROM user_progress WHERE levelId = :levelId")
    suspend fun getAverageAccuracyForLevel(levelId: Int): Float?

    @Query("SELECT COUNT(*) FROM user_progress WHERE levelId = :levelId")
    suspend fun getCompletedCountForLevel(levelId: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(progress: UserProgress)

    @Update
    suspend fun updateProgress(progress: UserProgress)

    @Delete
    suspend fun deleteProgress(progress: UserProgress)

    @Query("DELETE FROM user_progress")
    suspend fun deleteAllProgress()
}

/**
 * Data Access Object for achievements
 */
@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC")
    suspend fun getAllAchievements(): List<Achievement>

    @Query("SELECT * FROM achievements WHERE unlocked = 1")
    suspend fun getUnlockedAchievements(): List<Achievement>

    @Query("SELECT * FROM achievements WHERE unlocked = 0")
    suspend fun getLockedAchievements(): List<Achievement>

    @Query("SELECT * FROM achievements WHERE name = :name")
    suspend fun getAchievementByName(name: String): Achievement?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: Achievement)

    @Update
    suspend fun updateAchievement(achievement: Achievement)

    @Delete
    suspend fun deleteAchievement(achievement: Achievement)

    @Query("DELETE FROM achievements")
    suspend fun deleteAllAchievements()
}

/**
 * Type converters for Room database
 */
class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): java.util.Date? {
        return value?.let { java.util.Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: java.util.Date?): Long? {
        return date?.time
    }
}

/**
 * Database migration for future schema changes
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Add new columns or tables here when needed
    }
}

/**
 * Database helper class for easy access
 */
class DatabaseHelper(private val context: Context) {
    private var database: AppDatabase? = null

    suspend fun getDatabase(): AppDatabase {
        if (database == null) {
            database = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "dyslexia_app_database"
            )
            .fallbackToDestructiveMigration()
            .build()
        }
        return database!!
    }

    suspend fun initializeAchievements() {
        val db = getDatabase()
        val achievementDao = db.achievementDao()
        
        val achievements = listOf(
            Achievement(
                name = "First Steps",
                description = "Complete your first tracing",
                iconRes = android.R.drawable.ic_btn_speak_now,
                unlocked = false
            ),
            Achievement(
                name = "Letter Master",
                description = "Complete all uppercase letters",
                iconRes = android.R.drawable.ic_menu_edit,
                unlocked = false
            ),
            Achievement(
                name = "Number Wizard",
                description = "Complete all numbers",
                iconRes = android.R.drawable.ic_menu_sort_by_size,
                unlocked = false
            ),
            Achievement(
                name = "Word Explorer",
                description = "Complete 10 words",
                iconRes = android.R.drawable.ic_menu_agenda,
                unlocked = false
            ),
            Achievement(
                name = "Perfect Score",
                description = "Achieve 100% accuracy on any level",
                iconRes = android.R.drawable.star_on,
                unlocked = false
            )
        )

        achievements.forEach { achievement ->
            achievementDao.insertAchievement(achievement)
        }
    }

    suspend fun checkAndUnlockAchievements() {
        val db = getDatabase()
        val progressDao = db.userProgressDao()
        val achievementDao = db.achievementDao()

        // Check for "First Steps" achievement
        val firstSteps = achievementDao.getAchievementByName("First Steps")
        if (firstSteps != null && !firstSteps.unlocked) {
            val totalProgress = progressDao.getAllProgress()
            if (totalProgress.isNotEmpty()) {
                val unlockedAchievement = firstSteps.copy(
                    unlocked = true,
                    unlockedAt = System.currentTimeMillis()
                )
                achievementDao.updateAchievement(unlockedAchievement)
            }
        }

        // Check for "Letter Master" achievement
        val letterMaster = achievementDao.getAchievementByName("Letter Master")
        if (letterMaster != null && !letterMaster.unlocked) {
            val letterProgress = progressDao.getCompletedCountForLevel(1)
            if (letterProgress >= 26) { // All uppercase letters
                val unlockedAchievement = letterMaster.copy(
                    unlocked = true,
                    unlockedAt = System.currentTimeMillis()
                )
                achievementDao.updateAchievement(unlockedAchievement)
            }
        }

        // Check for "Number Wizard" achievement
        val numberWizard = achievementDao.getAchievementByName("Number Wizard")
        if (numberWizard != null && !numberWizard.unlocked) {
            val numberProgress = progressDao.getCompletedCountForLevel(3)
            if (numberProgress >= 10) { // All numbers
                val unlockedAchievement = numberWizard.copy(
                    unlocked = true,
                    unlockedAt = System.currentTimeMillis()
                )
                achievementDao.updateAchievement(unlockedAchievement)
            }
        }

        // Check for "Perfect Score" achievement
        val perfectScore = achievementDao.getAchievementByName("Perfect Score")
        if (perfectScore != null && !perfectScore.unlocked) {
            val allProgress = progressDao.getAllProgress()
            val hasPerfectScore = allProgress.any { it.accuracy >= 100f }
            if (hasPerfectScore) {
                val unlockedAchievement = perfectScore.copy(
                    unlocked = true,
                    unlockedAt = System.currentTimeMillis()
                )
                achievementDao.updateAchievement(unlockedAchievement)
            }
        }
    }
}
