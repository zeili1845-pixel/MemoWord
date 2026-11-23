package com.momeword.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WordbookEntity::class,
        WordEntity::class,
        PhraseEntity::class,
        IdiomEntity::class,
        AiAssociationCacheEntity::class,
        MemoryStateEntity::class,
        StudyLogEntity::class,
        ChatMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MomeWordDatabase : RoomDatabase() {
    abstract fun wordbookDao(): WordbookDao
    abstract fun wordDao(): WordDao
    abstract fun phraseDao(): PhraseDao
    abstract fun idiomDao(): IdiomDao
    abstract fun aiCacheDao(): AiCacheDao
    abstract fun memoryStateDao(): MemoryStateDao
    abstract fun studyLogDao(): StudyLogDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: MomeWordDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE words ADD COLUMN sensesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE words ADD COLUMN wordFormsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_createdAt` ON `chat_messages` (`createdAt`)")
                // Remove old sparse local starter wordbooks while keeping user downloaded/imported books
                db.execSQL("DELETE FROM wordbooks WHERE sourceType = 'BUILTIN'")
            }
        }

        fun getInstance(context: Context): MomeWordDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MomeWordDatabase::class.java,
                    "momeword.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
