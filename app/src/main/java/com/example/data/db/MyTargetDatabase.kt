package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TargetEntity::class,
        TaskEntity::class,
        ChallengeDayEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MyTargetDatabase : RoomDatabase() {
    abstract fun myTargetDao(): MyTargetDao

    companion object {
        const val DATABASE_NAME = "mytarget_offline.db"

        @Volatile
        private var INSTANCE: MyTargetDatabase? = null

        private val NO_OP_MIGRATIONS = emptyArray<Migration>()

        fun getInstance(context: Context): MyTargetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyTargetDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(*NO_OP_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.execSQL("PRAGMA foreign_keys = ON;")
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun createInMemory(context: Context): MyTargetDatabase =
            Room.inMemoryDatabaseBuilder(context, MyTargetDatabase::class.java)
                .allowMainThreadQueries()
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON;")
                    }
                })
                .build()
    }
}
