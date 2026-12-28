package com.sixeven.liftlog.data.model

enum class WeightUnit {
    KG,
    LB
}

/** What the user mainly trains for. Drives default plans, rest time and Train layout. */
enum class TrainingGoal(
    val title: String,
    val short: String,
    val description: String,
    val defaultRestSeconds: Int
) {
    BUILD_MUSCLE("Build muscle", "Muscle", "Add size with moderate reps and solid volume.", 90),
    GET_STRONGER("Get stronger", "Strength", "Lift heavier with low reps and longer rests.", 150),
    LOSE_FAT("Lose fat", "Lean", "Keep your muscle with short rests, plus cardio.", 45),
    STAY_FIT("Stay fit", "Endurance", "Higher reps and cardio for all-round fitness.", 45);

    companion object {
        val DEFAULT = BUILD_MUSCLE
        fun fromName(name: String?): TrainingGoal? = entries.firstOrNull { it.name == name }
    }
}

/** How long the user has trained. Adjusts how many sets plans suggest. */
enum class ExperienceLevel(val title: String, val short: String, val description: String) {
    NEW("New to lifting", "New", "Less than 6 months, or coming back after a long break"),
    SOME("Some experience", "Some", "Training on and off for 6 months to 2 years"),
    EXPERIENCED("Experienced", "Experienced", "2+ years of steady training");

    companion object {
        val DEFAULT = SOME
        fun fromName(name: String?): ExperienceLevel? = entries.firstOrNull { it.name == name }
    }
}

/** How much the user moves outside of lifting; multiplies resting calories. */
enum class ActivityLevel(val title: String, val description: String, val factor: Double) {
    SEDENTARY("Mostly sitting", "Desk job or studying, little walking", 1.2),
    LIGHT("Lightly active", "On your feet part of the day, training 1–3 days", 1.375),
    ACTIVE("Active", "Training 3–5 days a week plus daily walking", 1.55),
    VERY_ACTIVE("Very active", "Physical job, or hard training most days", 1.725);

    companion object {
        fun fromName(name: String?): ActivityLevel? = entries.firstOrNull { it.name == name }
    }
}

/** Used only to estimate calorie needs; never shown to others. */
enum class Sex(val title: String) {
    FEMALE("Female"),
    MALE("Male"),
    UNSPECIFIED("Prefer not to say");

    companion object {
        fun fromName(name: String?): Sex? = entries.firstOrNull { it.name == name }
    }
}

data class Profile(
    val nickname: String,
    val avatarId: String,
    val unit: WeightUnit,
    val defaultRestSeconds: Int = 90,
    val weeklyGoal: Int = 3,
    val createdAt: Long = System.currentTimeMillis(),
    /** Null for profiles created before goals existed: the user hasn't chosen yet. */
    val trainingGoal: TrainingGoal? = null,
    val experience: ExperienceLevel? = null,
    /** Body details; all optional and kept on this device. */
    val heightCm: Double? = null,
    val activityLevel: ActivityLevel? = null,
    /** Calories added or removed by weekly check-ins. */
    val calorieAdjustment: Int = 0,
    /** Epoch day of the last weekly check-in the user answered. */
    val lastCheckInDay: Long? = null,
    val birthYear: Int? = null,
    val sex: Sex? = null,
    val goalWeightKg: Double? = null
)

data class BodyMeasurement(
    val id: String,
    val recordedAt: Long,
    val weightKg: Double,
    val waistCm: Double?
)
