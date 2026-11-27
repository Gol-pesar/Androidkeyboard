package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LearnedWordEntity::class,
        BigramEntity::class,
        ClipboardItemEntity::class,
        CustomThemeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SwiftFlowDatabase : RoomDatabase() {
    abstract fun learnedWordDao(): LearnedWordDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun customThemeDao(): CustomThemeDao

    companion object {
        @Volatile
        private var instance: SwiftFlowDatabase? = null

        fun getInstance(context: Context): SwiftFlowDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SwiftFlowDatabase::class.java,
                    "swiftflow_keyboard.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
