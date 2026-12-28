package com.sixeven.liftlog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ProfileEntity::class],
    version = 1,
    exportSchema = true
)
abstract class LiftLogDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
}
