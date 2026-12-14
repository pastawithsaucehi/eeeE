package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [TestSessionEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun testSessionDao(): TestSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        @Volatile
        private var INSTANCE_APP: Context? = null

        fun getInstance(context: Context): AppDatabase {
            val appCtx = context.applicationContext ?: context
            val existing = INSTANCE
            if (existing != null && INSTANCE_APP === appCtx) {
                return existing
            }
            return synchronized(this) {
                val locked = INSTANCE
                if (locked != null && INSTANCE_APP === appCtx) {
                    locked
                } else {
                    Room.databaseBuilder(
                        appCtx,
                        AppDatabase::class.java,
                        "spen_lab_db"
                    ).build().also {
                        INSTANCE = it
                        INSTANCE_APP = appCtx
                    }
                }
            }
        }
    }
}
