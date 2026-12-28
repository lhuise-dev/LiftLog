package com.sixeven.liftlog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        ExerciseEntity::class,
        AvatarPresetEntity::class,
        RankTierEntity::class,
        PointsLedgerEntity::class,
        PersonalRecordEntity::class,
        ProgressStateEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        SetEntity::class,
        BodyMetricEntity::class,
        FoodLogEntity::class
    ],
    version = 7,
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
    abstract fun pointsLedgerDao(): PointsLedgerDao
    abstract fun personalRecordDao(): PersonalRecordDao
    abstract fun progressStateDao(): ProgressStateDao
    abstract fun bodyMetricDao(): BodyMetricDao
    abstract fun foodLogDao(): FoodLogDao
}
