package com.example.bulksms.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneUtilsTest {

    @Test
    fun `normalize keeps plus and strips formatting`() {
        assertEquals("+79001234567", PhoneUtils.normalize(" +7 (900) 123-45-67 "))
    }

    @Test
    fun `parseList keeps spaces inside a single number`() {
        assertEquals(
            listOf("+79000000001", "+79001111111"),
            PhoneUtils.parseList("+7 900 000-00-01, +7 900 111-11-11")
        )
    }

    @Test
    fun `parseList supports semicolons and new lines`() {
        assertEquals(
            listOf("+79000000001", "+79001111111"),
            PhoneUtils.parseList("+79000000001;+79001111111\n")
        )
    }

    @Test
    fun `parseList removes duplicates`() {
        assertEquals(
            listOf("+79000000001"),
            PhoneUtils.parseList("+79000000001, +7 900 000-00-01")
        )
    }

    @Test
    fun `parseList drops invalid entries`() {
        assertEquals(emptyList<String>(), PhoneUtils.parseList("12, abc, ;"))
    }

    @Test
    fun `isValid checks digit count`() {
        assertTrue(PhoneUtils.isValid("+79001234567"))
        assertFalse(PhoneUtils.isValid("12"))
        assertFalse(PhoneUtils.isValid("1".repeat(16)))
    }
}
