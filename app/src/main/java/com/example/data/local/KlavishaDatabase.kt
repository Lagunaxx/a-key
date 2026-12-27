package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ClipboardEntity::class,
        LearnedWordEntity::class,
        WordBigramEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class KlavishaDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao
    abstract fun wordLearningDao(): WordLearningDao

    companion object {
        @Volatile
        private var INSTANCE: KlavishaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learned_words` (
                        `normalized` TEXT NOT NULL,
                        `langCode` TEXT NOT NULL,
                        `displayWord` TEXT NOT NULL,
                        `frequency` INTEGER NOT NULL,
                        `lastUsedMs` INTEGER NOT NULL,
                        PRIMARY KEY(`normalized`, `langCode`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `word_bigrams` (
                        `prevWord` TEXT NOT NULL,
                        `nextWord` TEXT NOT NULL,
                        `langCode` TEXT NOT NULL,
                        `frequency` INTEGER NOT NULL,
                        `lastUsedMs` INTEGER NOT NULL,
                        PRIMARY KEY(`prevWord`, `nextWord`, `langCode`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KlavishaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KlavishaDatabase::class.java,
                    "klavisha_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
