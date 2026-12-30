package com.powerlock.security

import com.powerlock.security.core.GuardPasscodeHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardPasscodeHasherTest {

    @Test
    fun formatValidationAcceptsFourToEightDigitsOnly() {
        assertTrue(GuardPasscodeHasher.isValidFormat("1234"))
        assertTrue(GuardPasscodeHasher.isValidFormat("98765432"))
        assertFalse(GuardPasscodeHasher.isValidFormat("123"))
        assertFalse(GuardPasscodeHasher.isValidFormat("123456789"))
        assertFalse(GuardPasscodeHasher.isValidFormat("12ab"))
    }

    @Test
    fun hashIsSaltedAndNeverStoresPlaintext() {
        val passcode = "2580"
        val first = GuardPasscodeHasher.hash(passcode)
        val second = GuardPasscodeHasher.hash(passcode)

        assertNotEquals(passcode, first.hashBase64)
        assertNotEquals(first.saltBase64, second.saltBase64)
        assertNotEquals(first.hashBase64, second.hashBase64)

        assertTrue(GuardPasscodeHasher.verify(passcode, first.saltBase64, first.hashBase64))
        assertTrue(GuardPasscodeHasher.verify(passcode, second.saltBase64, second.hashBase64))
        assertFalse(GuardPasscodeHasher.verify("9999", first.saltBase64, first.hashBase64))
    }

    @Test
    fun verifyRejectsBlankOrCorruptedRecords() {
        assertFalse(GuardPasscodeHasher.verify("1234", "", ""))
        assertFalse(GuardPasscodeHasher.verify("1234", "!!!bad!!!", "###bad###"))
    }
}
