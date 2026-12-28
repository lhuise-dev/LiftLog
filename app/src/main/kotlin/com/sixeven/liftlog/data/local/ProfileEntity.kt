package com.sixeven.liftlog.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.sixeven.liftlog.data.model.ActivityLevel
import androidx.room.PrimaryKey
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.data.model.WeightUnit

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = PROFILE_ROW_ID,
    val nickname: String,
    val avatarId: String,
    val unit: String,
    val defaultRestSeconds: Int,
    val weeklyGoal: Int,
    val createdAt: Long,
    val trainingGoal: String? = null,
    val experience: String? = null,
    val heightCm: Double? = null,
    val birthYear: Int? = null,
    val sex: String? = null,
    val goalWeightKg: Double? = null,
    val activityLevel: String? = null,
    @ColumnInfo(defaultValue = "0") val calorieAdjustment: Int = 0,
    val lastCheckInDay: Long? = null
) {
    fun toModel() = Profile(
        nickname = nickname,
        avatarId = avatarId,
        unit = WeightUnit.valueOf(unit),
        defaultRestSeconds = defaultRestSeconds,
        weeklyGoal = weeklyGoal,
        createdAt = createdAt,
        trainingGoal = TrainingGoal.fromName(trainingGoal),
        experience = ExperienceLevel.fromName(experience),
        heightCm = heightCm,
        birthYear = birthYear,
        sex = Sex.fromName(sex),
        goalWeightKg = goalWeightKg,
        activityLevel = ActivityLevel.fromName(activityLevel),
        calorieAdjustment = calorieAdjustment,
        lastCheckInDay = lastCheckInDay
    )

    companion object {
        const val PROFILE_ROW_ID = 1

        fun fromModel(profile: Profile) = ProfileEntity(
            nickname = profile.nickname,
            avatarId = profile.avatarId,
            unit = profile.unit.name,
            defaultRestSeconds = profile.defaultRestSeconds,
            weeklyGoal = profile.weeklyGoal,
            createdAt = profile.createdAt,
            trainingGoal = profile.trainingGoal?.name,
            experience = profile.experience?.name,
            heightCm = profile.heightCm,
            birthYear = profile.birthYear,
            sex = profile.sex?.name,
            goalWeightKg = profile.goalWeightKg,
            activityLevel = profile.activityLevel?.name,
            calorieAdjustment = profile.calorieAdjustment,
            lastCheckInDay = profile.lastCheckInDay
        )
    }
}
