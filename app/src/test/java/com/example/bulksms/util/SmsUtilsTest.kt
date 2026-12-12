package com.example.bulksms.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsUtilsTest {

    @Test
    fun `empty text has zero parts`() {
        assertEquals(0, SmsUtils.estimateParts(""))
    }

    @Test
    fun `short latin text fits one part`() {
        assertEquals(1, SmsUtils.estimateParts("Hello team"))
    }

    @Test
    fun `long latin text becomes multipart`() {
        assertEquals(2, SmsUtils.estimateParts("a".repeat(161)))
    }

    @Test
    fun `cyrillic uses ucs2 limits`() {
        assertEquals(1, SmsUtils.estimateParts("а".repeat(70)))
        assertEquals(2, SmsUtils.estimateParts("а".repeat(71)))
    }
}
