package com.sixeven.liftlog.data.model

enum class WeightUnit {
    KG,
    LB
}

data class Profile(
    val nickname: String,
    val avatarId: String,
    val unit: WeightUnit,
    val defaultRestSeconds: Int = 90,
    val weeklyGoal: Int = 3,
    val createdAt: Long = System.currentTimeMillis()
)
