package com.example.ibuy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [AnnuncioEntity::class], version = 1, exportSchema = false)
abstract class IBuyDatabase : RoomDatabase() {
    abstract fun annuncioDao(): AnnuncioDao

    companion object {
        @Volatile
        private var INSTANCE: IBuyDatabase? = null

        fun getInstance(context: Context): IBuyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IBuyDatabase::class.java,
                    "ibuy_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}