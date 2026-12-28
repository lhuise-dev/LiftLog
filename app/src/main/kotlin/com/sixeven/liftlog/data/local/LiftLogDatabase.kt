package com.sixeven.liftlog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        ExerciseEntity::class,
        AvatarPresetEntity::class,
        RankTierEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        SetEntity::class
    ],
    version = 3,
    exportSchema = true
)
@androidx.room.TypeConverters(CatalogConverters::class)
abstract class LiftLogDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun avatarPresetDao(): AvatarPresetDao
    abstract fun rankTierDao(): RankTierDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
}
