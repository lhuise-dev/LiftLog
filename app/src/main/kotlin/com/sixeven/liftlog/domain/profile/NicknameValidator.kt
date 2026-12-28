package com.sixeven.liftlog.domain.profile

object NicknameValidator {
    fun normalize(input: String): String? =
        input.trim().takeIf { it.length in 2..20 }
}
