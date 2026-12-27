package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ClipboardEntity::class], version = 1, exportSchema = false)
abstract class KlavishaDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao

    companion object {
        @Volatile
        private var INSTANCE: KlavishaDatabase? = null

        fun getInstance(context: Context): KlavishaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KlavishaDatabase::class.java,
                    "klavisha_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
