package com.wanderwildwood.okiba.ui

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhenShortTest {
    private val zone = ZoneId.of("America/New_York")
    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    @Test fun theDateIsLeftOutOnlyOnTheSameDay() {
        assertTrue(sameDay(at("2026-12-31T00:01"), at("2026-12-31T23:59"), zone))
        // Minutes apart, but over midnight.
        assertFalse(sameDay(at("2026-12-31T23:58"), at("2027-01-01T00:02"), zone))
        // The same time a year on.
        assertFalse(sameDay(at("2025-12-31T09:00"), at("2026-12-31T09:00"), zone))
    }
}
