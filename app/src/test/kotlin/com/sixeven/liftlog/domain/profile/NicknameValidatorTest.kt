package com.sixeven.liftlog.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NicknameValidatorTest {
    @Test
    fun trimsValidNickname() {
        assertEquals("Lifter", NicknameValidator.normalize("  Lifter  "))
    }

    @Test
    fun rejectsNamesOutsideInclusiveLengthBounds() {
        assertNull(NicknameValidator.normalize(" A "))
        assertNull(NicknameValidator.normalize("abcdefghijklmnopqrstu"))
        assertEquals("ab", NicknameValidator.normalize(" ab "))
        assertEquals("abcdefghijklmnopqrst", NicknameValidator.normalize("abcdefghijklmnopqrst"))
    }

    @Test
    fun rejectsBlankNickname() {
        assertNull(NicknameValidator.normalize("   "))
    }
}
