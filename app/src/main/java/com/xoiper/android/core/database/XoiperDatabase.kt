package com.xoiper.android.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CallRecordEntity::class], version = 1, exportSchema = false)
abstract class XoiperDatabase : RoomDatabase() {
    abstract fun callDao(): CallDao

    companion object {
        @Volatile
        private var instance: XoiperDatabase? = null

        fun getInstance(context: Context): XoiperDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    XoiperDatabase::class.java,
                    "xoiper_db"
                ).build().also { instance = it }
            }
        }
    }
}
