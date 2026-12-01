package com.tanusha.topoff.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FillUpEntity::class], version = 1, exportSchema = false)
abstract class TopOffDatabase : RoomDatabase() {
    abstract fun fillUpDao(): FillUpDao

    companion object {
        @Volatile private var instance: TopOffDatabase? = null

        /** One database for the whole app (a "singleton"). */
        fun get(context: Context): TopOffDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TopOffDatabase::class.java,
                    "topoff.db"
                ).build().also { instance = it }
            }
    }
}
