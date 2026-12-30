package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Word::class, UserProfile::class, SentencePattern::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun sentencePatternDao(): SentencePatternDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE words ADD COLUMN partOfSpeech TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                    // Ignore if column already exists
                }
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sentence_patterns (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        structure TEXT NOT NULL,
                        pronunciation TEXT NOT NULL,
                        meaning TEXT NOT NULL,
                        example TEXT NOT NULL DEFAULT '',
                        exampleTranslation TEXT NOT NULL DEFAULT '',
                        topic TEXT NOT NULL DEFAULT 'Giao tiếp hàng ngày',
                        level TEXT NOT NULL DEFAULT 'A1',
                        isFavorite INTEGER NOT NULL DEFAULT 0,
                        dateAdded INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: try {
                    buildDatabase(context).also { INSTANCE = it }
                } catch (e: Exception) {
                    try {
                        context.applicationContext.deleteDatabase("english_master_database")
                    } catch (_: Exception) {}
                    buildDatabase(context).also { INSTANCE = it }
                }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "english_master_database"
            )
            .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
            .fallbackToDestructiveMigration(true)
            .fallbackToDestructiveMigrationOnDowngrade(true)
            .build()
        }
    }
}


