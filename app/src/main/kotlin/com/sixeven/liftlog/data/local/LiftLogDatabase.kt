package com.sixeven.liftlog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        ExerciseEntity::class,
        AvatarPresetEntity::class,
        RankTierEntity::class
    ],
    version = 2,
    exportSchema = true
)
@androidx.room.TypeConverters(CatalogConverters::class)
abstract class LiftLogDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun avatarPresetDao(): AvatarPresetDao
    abstract fun rankTierDao(): RankTierDao
}
